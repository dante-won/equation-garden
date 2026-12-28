package org.comseung.mylean.engine.api

import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.comseung.mylean.core.model.CardId
import kotlin.time.TimeSource

/**
 * 서버가 죽거나 멈춰도 증명을 이어 가게 해 주는 [ProofEngine].
 *
 * 증명 상태는 서버 프로세스 안에만 있어서 프로세스가 죽으면 번호(`stateId`)가 모두 사라진다.
 * 이 클래스는 번호마다 "어느 판을 열어 어떤 수를 차례로 두었는지"를 적어 두었다가,
 * 서버가 새로 뜨면 `start` 를 다시 보내고 필요한 번호까지 같은 수를 다시 둔다(재생).
 * Lean 은 같은 수에 같은 상태를 내므로 화면이 들고 있던 번호는 그대로 쓸 수 있다.
 *
 * 밖으로 내주는 번호는 이 클래스가 매긴 것이고 서버의 번호와는 따로 간다.
 *
 * 한 수가 서버를 멈추게 하면(정해진 시간 안에 답이 없음) 서버를 죽이고 그 수는 `timeout` 실패로 돌려준다.
 * 한 수에서 서버가 두 번 죽으면 그 수를 `other` 실패로 돌려준다. 어느 쪽이든 앞선 상태는 살아 있다.
 * 서버를 다시 띄우는 것조차 안 될 때만 [EngineException] 을 던진다.
 */
class RecoveringProofEngine(
    private val connector: EngineConnector,
    /** 서버를 띄우거나 재생하다 실패했을 때 몇 번까지 다시 해 볼지. */
    private val maxReconnects: Int = 2,
) : ProofEngine {

    /** 증명 상태 하나가 어떻게 만들어졌는지. 뿌리는 [level], 나머지는 [parent] 에 [tactic] 을 둔 것이다. */
    private class Node(val id: Long, val parent: Node?, val level: OpenLevel?, val tactic: String?) {
        /** 지금 떠 있는 서버에서의 번호. [epoch] 가 지금 서버의 것일 때만 맞다. */
        var real: StateId = StateId(-1)
        var epoch: Int = -1
    }

    private val mutex = Mutex()
    private var live: JsonLineProofEngine? = null
    private var epoch = 0
    private var contentVersion: String? = null
    private val theorems = ArrayList<TheoremSource>()
    private var info: EngineInfo? = null
    private val nodes = HashMap<Long, Node>()
    private var nextId = 0L

    /** 서버를 다시 띄운 횟수. 처음 띄운 것은 세지 않는다. */
    @Volatile
    var restarts: Int = 0
        private set

    /** 마지막으로 서버를 다시 띄워 원래 상태까지 재생하는 데 걸린 시간(ms). 아직 없으면 -1. */
    @Volatile
    var lastRecoveryMs: Double = -1.0
        private set

    /** 서버가 뜨면서 보낸 첫 줄. 아직 뜬 적이 없으면 null. */
    @Volatile
    var readyLine: String? = null
        private set

    override suspend fun start(contentVersion: String, customTheorems: List<TheoremSource>): EngineInfo =
        mutex.withLock {
            drop()
            nodes.clear()
            this.contentVersion = contentVersion
            theorems.clear()
            theorems.addAll(customTheorems)
            info = null
            ready(null)
            info ?: throw EngineException("start 의 응답이 없음")
        }

    override suspend fun openLevel(level: OpenLevel): TacticResult = mutex.withLock {
        adopt(runStep(null) { engine, _ -> engine.openLevel(level) }, parent = null, level = level, tactic = null)
    }

    override suspend fun runTactic(state: StateId, tactic: String): TacticResult = mutex.withLock {
        val node = nodes[state.value]
            ?: return@withLock TacticResult.Failure(EngineError(ErrorKind.OTHER, "unknown stateId ${state.value}"))
        adopt(runStep(node) { engine, real -> engine.runTactic(real!!, tactic) }, node, null, tactic)
    }

    override suspend fun preview(state: StateId, tactic: String): PreviewResult = mutex.withLock {
        val node = nodes[state.value]
            ?: return@withLock PreviewResult.Failure(EngineError(ErrorKind.OTHER, "unknown stateId ${state.value}"))
        retrying(node) { engine, real -> engine.preview(real!!, tactic) }
    }

    override suspend fun applicableCards(state: StateId, goal: Int): List<CardId> = mutex.withLock {
        val node = nodes[state.value] ?: return@withLock emptyList()
        retrying(node) { engine, real -> engine.applicableCards(real!!, goal) }
    }

    override suspend fun applicable(state: StateId, goal: Int): Applicable = mutex.withLock {
        val node = nodes[state.value] ?: return@withLock Applicable(emptyList())
        retrying(node) { engine, real -> engine.applicable(real!!, goal) }
    }

    override suspend fun checkStatement(text: String, name: String?): StatementCheck = mutex.withLock {
        retrying(null) { engine, _ -> engine.checkStatement(text, name) }
    }

    override suspend fun registerTheorem(theorem: TheoremSource, rules: ProofRules?): RegisterResult = mutex.withLock {
        retrying(null) { engine, _ -> engine.registerTheorem(theorem, rules) }.also {
            // 서버가 다시 뜨면 이 정리도 `start` 에 실어 보내야 한다.
            if (it is RegisterResult.Registered) theorems.add(theorem)
        }
    }

    override suspend fun release(states: List<StateId>?): Unit = mutex.withLock {
        val reals: List<StateId>? = if (states == null) {
            nodes.clear()
            null
        } else {
            states.mapNotNull { nodes.remove(it.value) }.filter { it.epoch == epoch }.map {
                // 자식이 재생될 때 이 상태가 다시 필요하면 새로 만들게 한다.
                it.epoch = -1
                it.real
            }
        }
        val engine = live ?: return@withLock
        if (reals != null && reals.isEmpty()) return@withLock
        try {
            engine.release(reals)
        } catch (e: EngineException) {
            // 서버가 죽었다면 버릴 상태도 없다. 다음 요청이 다시 띄운다.
            drop()
        }
    }

    override suspend fun close(): Unit = mutex.withLock {
        val engine = live
        live = null
        nodes.clear()
        try {
            engine?.close()
        } finally {
            connector.close()
        }
    }

    // ───────────── 안쪽 ─────────────

    /** 성공한 결과의 번호를 우리 번호로 바꾸고 족보에 적는다. */
    private fun adopt(result: TacticResult, parent: Node?, level: OpenLevel?, tactic: String?): TacticResult =
        when (result) {
            is TacticResult.Failure -> result
            is TacticResult.Success -> {
                val node = Node(nextId++, parent, level, tactic)
                node.real = result.state.id
                node.epoch = epoch
                nodes[node.id] = node
                TacticResult.Success(result.state.copy(id = StateId(node.id)))
            }
        }

    /**
     * 한 수(또는 판 열기)를 보낸다. 그 수에서 서버가 멈추거나 거듭 죽으면 실패 값으로 돌려준다.
     * 서버는 다음 요청 때 다시 뜬다.
     */
    private suspend fun runStep(
        node: Node?,
        call: suspend (JsonLineProofEngine, StateId?) -> TacticResult,
    ): TacticResult {
        var crashes = 0
        while (true) {
            val (engine, real) = ready(node)
            try {
                return call(engine, real)
            } catch (e: EngineException) {
                if (e.error != null) throw e
                drop()
                if (e.cause is EngineTimeoutException) {
                    return TacticResult.Failure(EngineError(ErrorKind.TIMEOUT, "$RESTARTED: did not answer in time: ${e.message}"))
                }
                if (++crashes >= 2) {
                    return TacticResult.Failure(EngineError(ErrorKind.OTHER, "$RESTARTED: stopped twice on this request: ${e.message}"))
                }
            }
        }
    }

    /** 상태를 바꾸지 않는 요청. 서버가 죽었으면 다시 띄워 한 번 더 보낸다. */
    private suspend fun <T> retrying(node: Node?, call: suspend (JsonLineProofEngine, StateId?) -> T): T {
        var failed = false
        while (true) {
            val (engine, real) = ready(node)
            try {
                return call(engine, real)
            } catch (e: EngineException) {
                if (e.error != null) throw e
                drop()
                if (failed) throw e
                failed = true
            }
        }
    }

    /**
     * 떠 있는 서버와, 그 서버에서 [node] 가 가진 번호를 준다.
     * 서버가 없으면 띄워서 `start` 를 보내고, [node] 가 그 서버에 없으면 뿌리부터 같은 수를 다시 둔다.
     */
    private suspend fun ready(node: Node?): Pair<JsonLineProofEngine, StateId?> {
        var last: EngineException? = null
        repeat(maxReconnects + 1) {
            val wasDown = live == null
            val t0 = TimeSource.Monotonic.markNow()
            try {
                val engine = live ?: connect()
                val real = node?.let { materialize(engine, it) }
                if (wasDown && epoch > 1) lastRecoveryMs = t0.elapsedNow().inWholeNanoseconds / 1e6
                return engine to real
            } catch (e: EngineException) {
                if (e.error != null) throw e
                last = e
                drop()
            }
        }
        throw last ?: EngineException("엔진을 띄우지 못함")
    }

    private suspend fun connect(): JsonLineProofEngine {
        val version = contentVersion ?: throw EngineException("start 를 먼저 불러야 함")
        val link = try {
            connector.connect()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw EngineException("엔진을 띄우지 못함: ${e.message}", cause = e)
        }
        epoch++
        if (epoch > 1) restarts++
        readyLine = link.readyLine
        val engine = JsonLineProofEngine(link)
        try {
            // 다시 띄울 때 통과하지 못하는 커스텀 정리가 있어도(처음과 같은 결과다) 계속 간다.
            info = engine.start(version, theorems.toList())
        } catch (e: EngineException) {
            try {
                link.close()
            } catch (_: IOException) {
            }
            throw e
        }
        live = engine
        return engine
    }

    /** [node] 를 지금 서버에 만든다. 이미 있으면 그 번호를 준다. */
    private suspend fun materialize(engine: JsonLineProofEngine, node: Node): StateId {
        val chain = ArrayList<Node>()
        var at: Node? = node
        while (at != null && at.epoch != epoch) {
            chain.add(at)
            at = at.parent
        }
        for (n in chain.asReversed()) {
            val parent = n.parent
            val result = if (parent == null) engine.openLevel(n.level!!) else engine.runTactic(parent.real, n.tactic!!)
            when (result) {
                is TacticResult.Success -> {
                    n.real = result.state.id
                    n.epoch = epoch
                }
                is TacticResult.Failure ->
                    throw EngineException("다시 띄운 엔진에서 같은 수가 통하지 않음: ${n.tactic ?: "openLevel"}: ${result.error.message}")
            }
        }
        return node.real
    }

    private suspend fun drop() {
        val engine = live ?: return
        live = null
        // close 는 shutdown 을 보내려 하지만 죽은 서버라면 그냥 지나간다.
        try {
            engine.close()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    companion object {
        /**
         * 수가 틀려서가 아니라 서버가 멈추거나 죽어서 실패한 수의 [EngineError.message] 머리말.
         * 서버는 이미 버렸고 다음 요청 때 새로 뜬다. 화면은 이것을 보고 "한 번 더 눌러 달라"고 말한다.
         */
        const val RESTARTED = "engine restarted"

        fun isRestart(error: EngineError): Boolean = error.message.startsWith(RESTARTED)
    }
}
