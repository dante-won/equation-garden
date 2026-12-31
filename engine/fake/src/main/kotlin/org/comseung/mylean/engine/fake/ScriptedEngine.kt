package org.comseung.mylean.engine.fake

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import org.comseung.mylean.core.model.CanonicalJson
import org.comseung.mylean.core.model.StageId
import org.comseung.mylean.engine.api.GardenProtocol
import org.comseung.mylean.engine.api.JsonLineProofEngine
import org.comseung.mylean.engine.api.LineTransport
import org.comseung.mylean.engine.api.ProofEngine

/** 녹화된 세션 하나. 서버의 시작 줄과, 요청·응답 줄의 쌍들. */
class Script(val name: String, val event: JsonObject, val exchanges: List<Pair<JsonObject, JsonObject>>) {

    companion object {
        /** golden 파일의 내용(시작 줄 하나, 그 뒤 요청과 응답이 번갈아)을 읽는다. */
        fun parse(name: String, text: String): Script {
            val lines = text.lines().filter { it.isNotBlank() }.map { Json.parseToJsonElement(it).jsonObject }
            require(lines.size % 2 == 1) { "$name: 시작 줄 하나와 요청·응답 쌍이어야 함" }
            return Script(name, lines.first(), lines.drop(1).chunked(2).map { it[0] to it[1] })
        }
    }
}

/**
 * 녹화된 응답으로 도는 가짜 엔진. Lean 없이 화면을 만들고 테스트하는 데 쓴다.
 *
 * 진짜 엔진과 같은 JSON 줄을 주고받는다([JsonLineProofEngine] 을 그대로 쓴다).
 * 녹화본에 있는 수만 둘 수 있고, 없는 수를 두면 `other` 오류가 돌아온다.
 */
object ScriptedEngine {

    /** 모듈에 들어 있는 녹화본(protocol/golden)의 이름. 테스트가 폴더 내용과 같은지 확인한다. */
    val bundled: List<String> = listOf(
        "recorded/01-rfl",
        "recorded/02-error-kinds",
        "recorded/03-zero-add",
        "recorded/04-add-comm",
        "recorded/05-bad-requests",
        "recorded/06-game-rules",
        "recorded/07-rule-bypass",
        "recorded/08-forest",
        "recorded/08-use",
        "recorded/09-cancel",
        "recorded/10-inequality",
        "recorded/11-value-needed",
        "recorded/12-have",
        "recorded/13-greenhouse",
        "recorded/14-iff",
        "recorded/15-induction-again",
        "recorded/16-set",
        "recorded/17-arrow-conclusion",
    )

    fun loadBundled(): List<Script> = bundled.map { name ->
        val text = readRecording("golden/$name.jsonl") ?: error("녹화본이 리소스에 없음: $name")
        Script.parse(name, text)
    }

    fun create(scripts: List<Script> = loadBundled()): ProofEngine = JsonLineProofEngine(ScriptedTransport(scripts))

    /**
     * 스테이지 녹화본(protocol/recordings/stages/<stageId>.jsonl). 스테이지마다 실제 서버와 주고받은 한 판으로,
     * 모범 풀이의 한 수 한 수와 그 사이의 `applicableCards`, 틀린 수 몇 개가 들어 있다. 녹화가 없는 스테이지는 건너뛴다.
     */
    fun loadStageRecordings(stageIds: List<StageId>): List<Script> = stageIds.mapNotNull { id ->
        readRecording("recordings/stages/$id.jsonl")?.let { text -> Script.parse("stages/$id", text) }
    }

    /**
     * 스테이지 녹화본만으로 도는 엔진. 증명 화면이 진짜 Lean 의 응답(식 트리, 오류 위치 포함)을 받는다.
     * golden 의 녹화본은 섞지 않는다. 같은 정리(`MyNat.zero_add`)를 여는 판이 거기에도 있어서다.
     *
     * 녹화본은 판을 열 때 그 판의 것만 읽는다. 모두 합치면 수십 MB 라서, 앱을 켤 때 한꺼번에 읽으면 폰의 메모리가 모자란다.
     */
    fun forStages(stageIds: List<StageId>): ProofEngine = JsonLineProofEngine(
        ScriptedTransport(
            names = stageIds.map { "stages/$it" },
            load = ::stageScript,
            // 판을 여는 줄만 읽는다. 어느 녹화본이 어느 정리를 여는지 알려고 모두를 다 풀어 읽지 않게.
            opens = { name -> stageOpens.getOrPut(name) { readOpens(name) } },
        ),
    )

    /** 마지막에 읽은 판의 녹화본 하나. 같은 판을 다시 열 때(이어하기, 새 엔진) 또 풀어 읽지 않는다. 녹화본은 바뀌지 않으니 나눠 써도 된다. */
    private var lastStage: Script? = null

    private fun stageScript(name: String): Script? {
        lastStage?.let { if (it.name == name) return it }
        return readRecording("recordings/$name.jsonl")?.let { text -> Script.parse(name, text) }?.also { lastStage = it }
    }

    /** 판의 녹화본이 여는 정리. 한 번 읽으면 엔진을 새로 만들어도 다시 읽지 않는다. `theorem` 과 `statement` 만 남긴다. */
    private val stageOpens = HashMap<String, List<JsonObject>>()

    private fun readOpens(name: String): List<JsonObject> =
        readRecording("recordings/$name.jsonl").orEmpty().lineSequence()
            .filter { OPEN_LEVEL in it }
            .map { Json.parseToJsonElement(it).jsonObject }
            .filter { it["cmd"]?.jsonPrimitive?.content == "openLevel" }
            .map { req -> JsonObject(req.filterKeys { it == "cmd" || it == "theorem" || it == "statement" }) }
            .toList()

    private const val OPEN_LEVEL = "\"cmd\":\"openLevel\""
}

/**
 * 녹화본에서 응답을 찾아 주는 길.
 *
 * 녹화본마다 stateId 가 0부터 시작하므로, 여기서 새 번호를 내주고 (녹화본, 녹화된 번호)와 짝지어 둔다.
 * 그래서 한 엔진에서 여러 스테이지를 차례로 열어도 번호가 겹치지 않는다.
 *
 * 녹화본은 이름만 받아 두고 쓸 때 읽을 수도 있다([load]). 그때는 마지막에 읽은 하나와, 열려 있는 상태가 붙든 것만 메모리에 남는다.
 */
class ScriptedTransport(
    private val names: List<String>,
    private val load: (String) -> Script?,
    private val opens: (String) -> List<JsonObject> = { name -> load(name)?.exchanges.orEmpty().map { it.first }.filter { it["cmd"]?.jsonPrimitive?.content == "openLevel" } },
) : LineTransport {

    constructor(scripts: List<Script>) : this(scripts.map { it.name }, scripts.associateBy { it.name }.let { byName -> { name -> byName[name] } })

    /** 판을 여는 요청(정리 이름이나 문장)마다 그것이 처음 나오는 녹화본의 이름. 처음 판을 열 때 한 번 만든다. */
    private val opening: Map<Pair<JsonElement?, JsonElement?>, String> by lazy {
        val found = HashMap<Pair<JsonElement?, JsonElement?>, String>()
        for (name in names) for (req in opens(name)) {
            val key = req["theorem"] to req["statement"]
            if (key !in found) found[key] = name
        }
        found
    }

    private data class Recorded(val script: Script, val stateId: Long)

    private var last: Script? = null

    private fun script(name: String): Script? {
        last?.let { if (it.name == name) return it }
        return load(name)?.also { last = it }
    }

    /** 녹화본을 차례로 하나씩. 다 붙들고 있지 않는다. */
    private val scripts: Sequence<Script> get() = names.asSequence().mapNotNull { script(it) }

    private val recordedOf = HashMap<Long, Recorded>()
    private val virtualOf = HashMap<Recorded, Long>()
    private var nextState = 0L

    override suspend fun exchange(requestLine: String): String {
        val request = Json.parseToJsonElement(requestLine).jsonObject
        val id = request["id"] ?: JsonPrimitive(0)
        val body = when (request["cmd"]?.jsonPrimitive?.content) {
            "start" -> start(request)
            "openLevel" -> openLevel(request)
            "runTactic", "applicableCards" -> onState(request)
            "release" -> release(request)
            "ping", "shutdown" -> buildJsonObject { put("ok", true) }
            "stats" -> buildJsonObject { put("ok", true); put("states", recordedOf.size); put("heartbeats", 0) }
            else -> anywhere(request)
        }
        val response = JsonObject(body + mapOf("id" to id, "us" to JsonPrimitive(0)))
        return CanonicalJson.write(response)
    }

    private fun start(request: JsonObject): JsonObject = buildJsonObject {
        put("ok", true)
        put("lean", scripts.firstOrNull()?.event?.get("lean")?.jsonPrimitive?.content ?: "scripted")
        put("protocol", GardenProtocol.VERSION)
        put("contentVersion", request["contentVersion"]?.jsonPrimitive?.content ?: "")
        put("failedTheorems", buildJsonArray { })
    }

    /** 같은 `theorem` 이나 `statement` 로 시작한 녹화본을 찾는다. 규칙 필드(`cards` 등)는 보지 않는다. */
    private fun openLevel(request: JsonObject): JsonObject {
        fun key(o: JsonObject) = o["theorem"] to o["statement"]
        val script = opening[key(request)]?.let { script(it) }
        for ((req, resp) in script?.exchanges.orEmpty()) {
            if (req["cmd"] == request["cmd"] && key(req) == key(request)) return translate(script!!, resp)
        }
        return notRecorded("이 스테이지는 녹화본에 없습니다")
    }

    /** `stateId` 가 가리키는 녹화본 안에서, 그 상태에 같은 요청을 한 줄을 찾는다. */
    private fun onState(request: JsonObject): JsonObject {
        val recorded = request["stateId"]?.jsonPrimitive?.long?.let { recordedOf[it] }
            ?: return notRecorded("unknown stateId ${request["stateId"]}")
        val wanted = strip(request) + ("stateId" to JsonPrimitive(recorded.stateId))
        for ((req, resp) in recorded.script.exchanges) {
            if (strip(req) == wanted) return translate(recorded.script, resp)
        }
        if (request["cmd"]?.jsonPrimitive?.content == "applicableCards") {
            return buildJsonObject { put("ok", true); put("cards", buildJsonArray { }) }
        }
        return notRecorded("녹화본에 없는 수입니다: ${request["tactic"]?.jsonPrimitive?.content}")
    }

    private fun release(request: JsonObject): JsonObject {
        val ids = request["stateIds"]
        if (ids == null) {
            recordedOf.clear()
            virtualOf.clear()
        } else {
            for (id in ids.jsonArray.map { it.jsonPrimitive.long }) {
                recordedOf.remove(id)?.let { virtualOf.remove(it) }
            }
        }
        return buildJsonObject { put("ok", true); put("states", recordedOf.size) }
    }

    /** 상태와 상관없는 요청(`checkStatement`, `registerTheorem`)은 어느 녹화본에서든 같은 줄을 찾는다. */
    private fun anywhere(request: JsonObject): JsonObject {
        val wanted = strip(request)
        for (script in scripts) for ((req, resp) in script.exchanges) {
            if (strip(req) == wanted) return resp
        }
        return notRecorded("녹화본에 없는 요청입니다")
    }

    /** 녹화된 응답의 stateId 를 이 엔진의 번호로 바꾼다. */
    private fun translate(script: Script, response: JsonObject): JsonObject {
        val recordedId = response["stateId"]?.jsonPrimitive?.long ?: return response
        val key = Recorded(script, recordedId)
        val virtual = virtualOf.getOrPut(key) { nextState++ }
        recordedOf[virtual] = key
        return JsonObject(response + ("stateId" to JsonPrimitive(virtual)))
    }

    private fun strip(request: JsonObject): Map<String, JsonElement> = request - "id"

    private fun notRecorded(message: String): JsonObject = buildJsonObject {
        put("ok", false)
        put("error", buildJsonObject { put("kind", "other"); put("message", message) })
    }
}
