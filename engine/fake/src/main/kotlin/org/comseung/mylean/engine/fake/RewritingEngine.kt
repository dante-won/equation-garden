package org.comseung.mylean.engine.fake

import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardFace
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.CardOp
import org.comseung.mylean.core.model.CardSlots
import org.comseung.mylean.core.model.CardId
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.expr.Equation
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.Rewrite
import org.comseung.mylean.core.model.expr.findAll
import org.comseung.mylean.core.model.expr.findFirst
import org.comseung.mylean.core.model.expr.replaceAt
import org.comseung.mylean.core.model.expr.shape
import org.comseung.mylean.core.model.expr.instantiate
import org.comseung.mylean.core.model.expr.print
import org.comseung.mylean.core.model.expr.rewrite
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.RwRule
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.model.tactic.TermRef
import org.comseung.mylean.engine.api.EngineError
import org.comseung.mylean.engine.api.EngineException
import org.comseung.mylean.engine.api.EngineInfo
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.GardenProtocol
import org.comseung.mylean.engine.api.Goal
import org.comseung.mylean.engine.api.Hyp
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.ProofRules
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.RegisterResult
import org.comseung.mylean.engine.api.StateId
import org.comseung.mylean.engine.api.StatementCheck
import org.comseung.mylean.engine.api.TacticResult
import org.comseung.mylean.engine.api.TheoremName
import org.comseung.mylean.engine.api.TheoremSource

/**
 * 손으로 쓴 가짜 엔진. Lean 없이 증명 화면을 만들고 테스트하는 데 쓴다(5단계).
 *
 * [ScriptedEngine] 은 녹화된 수만 받지만, 이 엔진은 `worlds.json` 의 스테이지와 카드를 읽어
 * 등식 바꿔 쓰기를 직접 흉내 낸다. 그래서 틀린 수, 다른 순서의 풀이, 되돌리기를 화면에서 마음껏 해 볼 수 있다.
 *
 * 받는 택틱은 `rfl`, `rw`(`←`, 인자, `at h`, 여러 규칙), `nth_rw`, `induction`, 「정돈」(`simp only [...]`)뿐이고
 * `rw` 는 게임의 것처럼 바꾸기만 하고 목표를 닫지 않는다. 「정돈」은 Lean 의 simp 를 어림한 것이다([tidy]).
 * 식은 `MyNat` 의 등식만 안다. 값을 내미는 `use` 는 받지 않는다([canPlay]). 규칙 검사(`card_not_owned`, `tactic_locked`)와 오류 7종의 모양은
 * 프로토콜 v1 을 따른다. Lean 과 다르게 판정할 수 있으므로 게임에는 쓰지 않는다. 판정의 기준은 Lean 이다.
 */
class RewritingEngine(private val worlds: Worlds) : ProofEngine {

    private class Rules(val cards: Set<CardId>?, val tactics: Set<String>?, val tidy: Set<CardId>?)

    private class Node(val goals: List<Goal>, val rules: Rules, val uses: Set<CardId>)

    private val states = HashMap<Long, Node>()
    private var nextState = 0L

    private val stageByTheorem = worlds.stages.associateBy { it.theorem }

    /**
     * 택틱 텍스트에 쓰는 짧은 이름(`add_zero`)과 전체 이름(`MyNat.add_zero`) 둘 다로 찾는다. 등록한 내 정리도 여기에 더해진다.
     * 가짜 엔진은 자연수 판만 다루므로 짧은 이름은 자연수 카드의 것이다(`mul_one` 은 군에도 있다).
     */
    private val cardByName: MutableMap<String, Card> = HashMap<String, Card>().also { map ->
        val playable = worlds.cards.filter { it.playable }
        for (card in playable) map[card.id] = card
        for (card in playable.filter { !it.id.startsWith(NAT_PREFIX) }) map[card.name] = card
        for (card in playable.filter { it.id.startsWith(NAT_PREFIX) }) map[card.name] = card
    }

    /** 등록한 내 정리, 등록한 순서대로. */
    private val custom = ArrayList<Card>()

    override suspend fun start(contentVersion: String, customTheorems: List<TheoremSource>): EngineInfo {
        if (contentVersion != worlds.contentVersion) {
            throw EngineException("start 실패: 콘텐츠 버전이 다릅니다 ($contentVersion ≠ ${worlds.contentVersion})")
        }
        return EngineInfo("fake", GardenProtocol.VERSION, worlds.contentVersion, emptyList())
    }

    override suspend fun openLevel(level: OpenLevel): TacticResult {
        val rules = Rules(level.cards?.toSet(), level.tactics?.toSet(), level.tidy?.toSet())
        // 내 정리의 식: 등식만 알고, 식에 나온 짧은 이름을 수로 꺼내 둔다(서버가 `∀` 로 묶는 것을 흉내 낸다).
        level.statement?.let { text ->
            if (Equation.ofCard(text) == null) return fail(ErrorKind.OTHER, "가짜 엔진은 등식만 엽니다: $text")
            val goal = Goal(case = "", hyps = variablesOf(text).map { Hyp(it, "MyNat") }, target = text)
            return success(Node(listOf(goal), rules, emptySet()))
        }
        val stage = stageByTheorem[level.theorem]
            ?: return fail(ErrorKind.OTHER, "가짜 엔진은 worlds.json 에 있는 스테이지만 엽니다: ${level.theorem ?: level.statement}")
        val goal = Goal(case = "", hyps = stage.goal.hyps.map { Hyp(it.name, it.type) }, target = stage.goal.target)
        return success(Node(listOf(goal), rules, emptySet()))
    }

    override suspend fun runTactic(state: StateId, tactic: String): TacticResult {
        val node = states[state.value] ?: return fail(ErrorKind.OTHER, "unknown stateId ${state.value}")
        val goal = node.goals.firstOrNull() ?: return fail(ErrorKind.OTHER, "no goals to be proved")
        val command = TacticParser.parse(tactic, goal.hyps.map { it.name }.toSet())
        val name = tacticName(command)
            ?: return fail(ErrorKind.PARSE, "<garden>:1:0: 가짜 엔진이 읽지 못한 택틱입니다: $tactic", pos = 0)
        // 「정돈」은 허용 택틱이 아니라 장착 목록으로 열린다(서버의 Rules.preCheck 와 같다).
        if (command is TacticCommand.Tidy) return tidy(node, goal, command)
        if (node.rules.tactics != null && name !in node.rules.tactics) {
            return fail(ErrorKind.TACTIC_LOCKED, "이 스테이지에서는 `$name` 를 쓸 수 없습니다", pos = 0, name = name)
        }
        // 가정을 바꿔 쓰는 `rw … at h` 는 따로 여는 택틱 카드다(함의 숲 2). 서버의 Rules.preCheck 와 같다.
        if (command is TacticCommand.Rw && command.at is Location.Hyp && node.rules.tactics != null && "at" !in node.rules.tactics) {
            return fail(ErrorKind.TACTIC_LOCKED, "이 스테이지에서는 가정을 바꿔 쓸 수 없습니다 (`at`)", pos = 0, name = "at")
        }
        return when (command) {
            TacticCommand.Rfl -> rfl(node, goal)
            is TacticCommand.Rw -> rw(node, goal, command)
            is TacticCommand.Induction -> induction(node, goal, command.variable)
            else -> fail(ErrorKind.OTHER, "가짜 엔진은 `$name` 를 흉내 내지 못합니다")
        }
    }

    override suspend fun applicableCards(state: StateId, goal: Int): List<CardId> {
        val node = states[state.value] ?: return emptyList()
        val target = node.goals.getOrNull(goal)?.let { Expr.parse(it.target) } ?: return emptyList()
        return (worlds.cards + custom).filter { card ->
            card.rewritable && (node.rules.cards == null || card.id in node.rules.cards) &&
                // 맞기는 하지만 아무것도 바꾸지 못하는 카드(2 + 2 에 add_comm)는 서버도 세지 않는다.
                Equation.ofCard(card.statement)?.let { (target.rewrite(it) as? Rewrite.Done)?.result }.let { it != null && it != target }
        }.map { it.id }
    }

    /**
     * 내 정리는 어림으로만 다룬다. 식은 등식이면 받고, 이름은 길이와 겹침만 본다. 등록은 증명을 다시 두지 않고 그대로 믿는다:
     * 화면(온실)을 Lean 없이 만들고 테스트하는 데 쓰는 것이고, 판정의 기준은 Lean 이다.
     */
    override suspend fun checkStatement(text: String, name: String?): StatementCheck {
        if (Equation.ofCard(text) == null) {
            return StatementCheck.Rejected(EngineError(ErrorKind.PARSE, "<garden>:1:${text.length}: 가짜 엔진은 등식만 읽습니다", pos = text.length))
        }
        val vars = variablesOf(text)
        val face = CardFace(text, rewritable = true, op = CardOp.ofStatement(text).id, slots = CardSlots(nums = vars))
        val statement = if (vars.isEmpty()) text else "∀ (${vars.joinToString(" ")} : MyNat), $text"
        if (name == null) return StatementCheck.Accepted(statement, face)
        val problem = when {
            name.length < 3 -> EngineError(ErrorKind.NAME_INVALID, "이름은 세 글자 이상이어야 합니다")
            name.any { !(it.isLetterOrDigit() || it == '_') } -> EngineError(ErrorKind.NAME_INVALID, "이름에는 글자, 숫자, _ 만 쓸 수 있습니다")
            name in cardByName || written(name) in cardByName -> EngineError(ErrorKind.NAME_TAKEN, "`$name` 은(는) 이미 있는 이름입니다", name = name)
            else -> null
        }
        return if (problem != null) StatementCheck.Accepted(statement, face, nameProblem = problem)
        else StatementCheck.Accepted(statement, face, name = TheoremName("$CUSTOM_PREFIX${written(name)}", written(name)))
    }

    override suspend fun registerTheorem(theorem: TheoremSource, rules: ProofRules?): RegisterResult {
        val short = theorem.name.removePrefix(CUSTOM_PREFIX)
        if (short == theorem.name || short.isEmpty()) {
            return RegisterResult.Rejected(EngineError(ErrorKind.NAME_INVALID, "a custom theorem needs a name in `Garden.Custom`"))
        }
        if (theorem.name in cardByName) {
            return RegisterResult.Rejected(EngineError(ErrorKind.NAME_TAKEN, "`$short` 은(는) 이미 있는 이름입니다", name = short))
        }
        if (Equation.ofCard(theorem.statement) == null) {
            return RegisterResult.Rejected(EngineError(ErrorKind.OTHER, "가짜 엔진은 등식만 등록합니다"))
        }
        val vars = variablesOf(theorem.statement)
        val face = CardFace(theorem.statement, rewritable = true, op = CardOp.ofStatement(theorem.statement).id, slots = CardSlots(nums = vars))
        val card = Card(theorem.name, short, CardKind.CUSTOM, theorem.statement, rewritable = true)
        custom.add(card)
        cardByName[short] = card
        cardByName[theorem.name] = card
        // 증명에 쓴 카드는 둔 수에 적힌 이름에서 읽는다.
        val used = theorem.script.flatMap { line -> NAME.findAll(line).mapNotNull { cardByName[it.value]?.id } }.distinct().filter { it != theorem.name }
        return RegisterResult.Registered(theorem.name, short, face, used)
    }

    /** 한글 이름은 Lean 이 `«»` 로 감싸 적는다. 서버의 `writtenName` 을 어림한 것이다. */
    private fun written(name: String): String = if (name.all { it.code < 128 }) name else "«$name»"

    /** 식에 나온 수의 이름, 처음 나온 순서대로: 한 글자에 숫자나 `'` 가 붙은 이름. */
    private fun variablesOf(text: String): List<String> =
        VARIABLE.findAll(text).map { it.value }.distinct().toList()

    override suspend fun release(states: List<StateId>?) {
        if (states == null) this.states.clear() else states.forEach { this.states.remove(it.value) }
    }

    override suspend fun close() {
        states.clear()
    }

    /** 남아 있는 상태 수. 테스트가 `release` 를 확인하는 데 쓴다. */
    val liveStates: Int get() = states.size

    // ───────────── 택틱 ─────────────

    private fun tacticName(command: TacticCommand): String? = when (command) {
        TacticCommand.Rfl -> "rfl"
        // nth_rw 는 따로 여는 택틱 카드다(덧셈 4). 서버의 Rules.tacticCard 와 같다.
        is TacticCommand.Rw -> if (command.occurrence != null) "nth_rw" else "rw"
        is TacticCommand.Induction -> "induction"
        is TacticCommand.Exact -> "exact"
        is TacticCommand.Apply -> "apply"
        is TacticCommand.Intro -> "intro"
        is TacticCommand.Cases -> "cases"
        is TacticCommand.Use -> "use"
        is TacticCommand.Obtain -> "obtain"
        is TacticCommand.Have -> "have"
        is TacticCommand.Set -> "set"
        TacticCommand.Left -> "left"
        TacticCommand.Right -> "right"
        TacticCommand.Contradiction -> "contradiction"
        TacticCommand.Constructor -> "constructor"
        is TacticCommand.Tidy -> "simp only"
        is TacticCommand.Raw -> null
    }

    /** 게임의 rfl 은 양변이 글자 그대로 같을 때만 통과한다. */
    private fun rfl(node: Node, goal: Goal): TacticResult {
        val target = Expr.parse(goal.target) as? Expr.App
        if (target != null && target.op == "=" && target.args[0] == target.args[1]) {
            return success(Node(node.goals.drop(1), node.rules, node.uses))
        }
        val sides = target?.takeIf { it.op == "=" }?.args?.map { it.print() } ?: listOf(goal.target, "")
        return fail(
            ErrorKind.OTHER,
            "Tactic `rfl` failed: The left-hand side\n  ${sides[0]}\nis not definitionally equal to the right-hand side\n  ${sides[1]}\n\n${context(goal)}",
        )
    }

    private fun rw(node: Node, goal: Goal, command: TacticCommand.Rw): TacticResult {
        var hyps = goal.hyps
        var target = Expr.parse(goal.target) ?: return fail(ErrorKind.OTHER, "가짜 엔진이 읽지 못한 목표입니다: ${goal.target}")
        val uses = node.uses.toMutableSet()
        for (rule in command.rules) {
            val equation = when (val r = resolve(rule, hyps, node.rules, uses)) {
                is Resolved.Ok -> r.equation
                is Resolved.Error -> return TacticResult.Failure(r.error)
            }
            when (val at = command.at) {
                Location.Goal -> target = when (val r = target.rewrite(equation, command.occurrence)) {
                    is Rewrite.Done -> r.result
                    else -> return rewriteFailure(r, "target expression", target.print(), Goal(goal.case, hyps, target.print()))
                }
                is Location.Hyp -> {
                    val hyp = hyps.firstOrNull { it.name == at.name }
                        ?: return fail(ErrorKind.UNKNOWN_NAME, "Unknown identifier `${at.name}`", name = at.name)
                    val type = Expr.parse(hyp.type)?.takeIf { hyp.type != "MyNat" }
                        ?: return fail(ErrorKind.OTHER, "`${at.name}` 은 식이 아닙니다")
                    val rewritten = when (val r = type.rewrite(equation, command.occurrence)) {
                        is Rewrite.Done -> r.result
                        else -> return rewriteFailure(r, "hypothesis `${at.name}`", hyp.type, Goal(goal.case, hyps, target.print()))
                    }
                    hyps = hyps.map { if (it.name == at.name) Hyp(it.name, rewritten.print()) else it }
                }
            }
        }
        // 게임의 rw 는 바꾸기만 한다(Lean 의 rw 와 달리 rfl 을 해 보지 않는다).
        // 양변이 같아져도 목표는 남고, 플레이어가 rfl 로 닫는다.
        val goals = listOf(Goal(goal.case, hyps, target.print())) + node.goals.drop(1)
        return success(Node(goals, node.rules, uses))
    }

    /**
     * 「정돈」: 장착한 카드를 왼쪽에서 오른쪽으로, 더 바꿀 곳이 없을 때까지 쓴다. 양변이 같아지면 목표를 닫는다.
     *
     * Lean 의 simp 를 어림한 것이다. `add_comm` 처럼 양변의 모양이 같은 카드는 끝없이 돌 수 있으므로,
     * simp 의 "순서 있는 바꿔 쓰기"처럼 바꾼 식이 글자 순서로 더 앞설 때만 쓴다.
     * 진짜 simp 와 결과의 모양이 다를 수 있으니 판정의 기준은 여전히 Lean 이다.
     */
    private fun tidy(node: Node, goal: Goal, command: TacticCommand.Tidy): TacticResult {
        val rules = node.rules
        val locked = when {
            rules.tidy != null -> rules.tidy.isEmpty()
            rules.tactics != null -> "tidy" !in rules.tactics
            else -> false
        }
        if (locked) return fail(ErrorKind.TACTIC_LOCKED, "이 스테이지에서는 `simp only` 를 쓸 수 없습니다", pos = 0, name = "simp only")
        val uses = node.uses.toMutableSet()
        val equations = ArrayList<Equation>()
        for (name in command.equipped) {
            val hyp = goal.hyps.firstOrNull { it.name == name }
            if (hyp != null) {
                equations += Equation.ofHyp(hyp.type) ?: return fail(ErrorKind.OTHER, "`$name` 은 등식이 아닙니다")
                continue
            }
            val card = cardByName[name] ?: return fail(ErrorKind.UNKNOWN_NAME, "Unknown identifier `$name`", name = name)
            if (rules.tidy != null && card.id !in rules.tidy) {
                val message = if (rules.cards == null || card.id in rules.cards) {
                    "`${card.name}` 카드는 「정돈」에 장착되어 있지 않습니다"
                } else {
                    "`${card.name}` 카드를 아직 가지고 있지 않습니다"
                }
                return fail(ErrorKind.CARD_NOT_OWNED, message, name = card.id)
            }
            if (rules.tidy == null && rules.cards != null && card.id !in rules.cards) {
                return fail(ErrorKind.CARD_NOT_OWNED, "`${card.name}` 카드를 아직 가지고 있지 않습니다", name = card.id)
            }
            uses.add(card.id)
            equations += Equation.ofCard(card.statement) ?: return fail(ErrorKind.OTHER, "`${card.name}` 은 등식이 아닙니다")
        }
        var target = Expr.parse(goal.target) ?: return fail(ErrorKind.OTHER, "가짜 엔진이 읽지 못한 목표입니다: ${goal.target}")
        var steps = 0
        search@ while (steps < TIDY_STEPS) {
            for (equation in equations) {
                // 양변의 모양이 같은 카드(순서만 바꾸는 카드)는 식이 글자 순서로 앞설 때만 쓴다.
                val permutes = equation.lhs.shape(equation.patternVars) == equation.rhs.shape(equation.patternVars)
                for (match in target.findAll(equation.lhs, equation.patternVars)) {
                    val from = equation.lhs.instantiate(match.binding)
                    val to = equation.rhs.instantiate(match.binding)
                    if (from == to || (permutes && to.print() >= from.print())) continue
                    target = target.replaceAt(match.path, to)
                    steps++
                    continue@search
                }
            }
            break
        }
        if (steps == 0) return fail(ErrorKind.OTHER, "`simp` made no progress\n\n${context(goal)}")
        if (steps >= TIDY_STEPS) return fail(ErrorKind.TIMEOUT, "(deterministic) timeout: 「정돈」이 끝나지 않습니다")
        val sides = (target as? Expr.App)?.takeIf { it.op == "=" }?.args
        val rest = node.goals.drop(1)
        // simp 는 양변이 같아지면 목표를 닫는다(rw 와 다르다).
        val goals = if (sides != null && sides[0] == sides[1]) rest else listOf(Goal(goal.case, goal.hyps, target.print())) + rest
        return success(Node(goals, rules, uses))
    }

    private sealed interface Resolved {
        class Ok(val equation: Equation) : Resolved
        class Error(val error: EngineError) : Resolved
    }

    /** 규칙의 이름을 등식으로 바꾼다. 가정이 카드보다 먼저다. */
    private fun resolve(rule: RwRule, hyps: List<Hyp>, rules: Rules, uses: MutableSet<CardId>): Resolved {
        val term = rule.term
        fun error(kind: ErrorKind, message: String, name: String? = null) = Resolved.Error(EngineError(kind, message, name = name))
        val args = (term as? TermRef.Card)?.args.orEmpty()
        val hyp = hyps.firstOrNull { it.name == term.name }
        val base = if (hyp != null) {
            if (args.isNotEmpty()) return error(ErrorKind.OTHER, "가정 `${term.name}` 에는 인자를 줄 수 없습니다")
            Equation.ofHyp(hyp.type) ?: return error(ErrorKind.OTHER, "`${term.name}` 은 등식이 아닙니다")
        } else {
            val card = cardByName[term.name]
                ?: return error(ErrorKind.UNKNOWN_NAME, "Unknown identifier `${term.name}`", term.name)
            if (rules.cards != null && card.id !in rules.cards) {
                return error(ErrorKind.CARD_NOT_OWNED, "`${card.name}` 카드를 아직 가지고 있지 않습니다", card.id)
            }
            uses.add(card.id)
            Equation.ofCard(card.statement) ?: return error(ErrorKind.OTHER, "`${card.name}` 은 등식이 아닙니다")
        }
        val parsedArgs = args.map { Expr.parse(it) ?: return error(ErrorKind.PARSE, "<garden>: expected term: $it") }
        val applied = base.applyArgs(parsedArgs)
            ?: return error(ErrorKind.OTHER, "`${term.name}` 에 인자가 너무 많습니다")
        return Resolved.Ok(if (rule.reverse) applied.reversed() else applied)
    }

    private fun rewriteFailure(result: Rewrite, where: String, text: String, goal: Goal): TacticResult = when (result) {
        is Rewrite.NoMatch -> fail(
            ErrorKind.REWRITE_NO_MATCH,
            "Tactic `rewrite` failed: Did not find an occurrence of the pattern\n  ${result.pattern.print()}\nin the $where\n  $text\n\n${context(goal)}",
        )
        // 찾을 모양이 빈칸 하나뿐일 때(거꾸로 쓴 add_zero). 진짜 서버도 이 경우를 rewrite_no_match 로 가른다(protocol/recordings/stages/seed.4).
        is Rewrite.Underdetermined -> if (result.pattern is Expr.Var) fail(
            ErrorKind.REWRITE_NO_MATCH,
            "Invalid rewrite argument: The pattern to be substituted is a metavariable (`?${result.pattern.print()}`) in this equality",
        ) else fail(
            // 맞는 곳은 있지만 바꿔 넣을 식에 빈칸이 남을 때(거꾸로 쓴 mul_zero). 진짜 서버는 이런 수를 두지 않는다(golden/recorded/11-value-needed).
            ErrorKind.VALUE_NEEDED,
            "이 카드를 어느 수에 쓸지 정해지지 않았습니다. 카드에 수를 적어 주세요 (예: rw [← mul_zero a])",
        )
        is Rewrite.NoSuchOccurrence -> fail(
            ErrorKind.REWRITE_NO_MATCH,
            "Tactic `rewrite` failed: 그 번째 자리가 없습니다 (맞는 곳 ${result.found}곳)\n\n${context(goal)}",
        )
        is Rewrite.Done -> error("실패가 아님")
    }

    /** 게임의 `induction n`: 0 일 때와 `succ k` 일 때로 가르고, 귀납 가정은 `ih` 다. */
    private fun induction(node: Node, goal: Goal, variable: String): TacticResult {
        val hyp = goal.hyps.firstOrNull { it.name == variable }
            ?: return fail(ErrorKind.UNKNOWN_NAME, "Unknown identifier `$variable`", name = variable)
        if (hyp.type != "MyNat") return fail(ErrorKind.OTHER, "`$variable` 은 수가 아닙니다")
        val target = Expr.parse(goal.target) ?: return fail(ErrorKind.OTHER, "가짜 엔진이 읽지 못한 목표입니다: ${goal.target}")
        val others = goal.hyps.filter { it.name != variable }
        if (others.any { it.type != "MyNat" && variable in it.type.split(Regex("[^\\p{L}\\p{Nd}\\p{Nl}\\p{No}_']+")) }) {
            return fail(ErrorKind.OTHER, "가짜 엔진은 `$variable` 이 가정에 나올 때의 귀납을 흉내 내지 못합니다")
        }
        fun with(e: Expr) = target.instantiate(mapOf(variable to e)).print()
        val k = Expr.Var("k")
        val zero = Goal("zero", others, with(Expr.Lit("0")))
        val succ = Goal(
            "succ",
            others + Hyp("k", "MyNat") + Hyp("ih", with(k)),
            with(Expr.App("succ", listOf(k))),
        )
        return success(Node(listOf(zero, succ) + node.goals.drop(1), node.rules, node.uses))
    }

    // ───────────── 응답 ─────────────

    private fun success(node: Node): TacticResult {
        val id = nextState++
        states[id] = node
        val done = node.goals.isEmpty()
        return TacticResult.Success(
            ProofState(
                id = StateId(id),
                goals = node.goals,
                done = done,
                proofOk = if (done) true else null,
                proofError = null,
                uses = if (done) node.uses.toList() else emptyList(),
            ),
        )
    }

    private fun fail(kind: ErrorKind, message: String, pos: Int? = null, name: String? = null): TacticResult =
        TacticResult.Failure(EngineError(kind, message, pos, name))

    companion object {
        /** 「정돈」이 바꿔 쓰는 횟수의 한도. 넘으면 서버처럼 `timeout` 이다. */
        private const val TIDY_STEPS = 400

        /**
         * 이 엔진으로 끝까지 둘 수 있는 판인가. 값을 내미는 `use` 는 흉내 내지 않는다(목표가 등식이 아니다).
         * 그런 판은 녹화본([ScriptedEngine])과 진짜 서버로 확인한다.
         */
        fun canPlay(stage: Stage): Boolean = stage.solution.none { it == "use" || it.startsWith("use ") }

        /** 가짜 엔진이 흉내 내지 못하는 택틱 카드: 가정을 다루는 함의 숲과 소거의 수. */
        private val BEYOND = setOf("exact", "at", "intro", "apply", "contradiction", "cases", "obtain", "left", "right", "have", "set", "cases_or", "cases_and", "constructor")

        /**
         * 이 판을 가짜 엔진으로 끝까지 풀 수 있는지. 가짜 엔진은 등식을 바꿔 쓰는 수(`rfl`, `rw`, `induction`, 「정돈」)만 안다.
         * 함의 숲처럼 가정을 다루는 판은 진짜 서버의 녹화본([ScriptedEngine.forStages])으로 돌린다([forStage]).
         */
        fun supports(stage: Stage): Boolean =
            stage.theorem.startsWith(NAT_PREFIX) && stage.tactics.none { it in BEYOND } && canPlay(stage)

        /** [stage] 를 열 수 있는 가짜 엔진. `start` 까지 마친 것을 돌려준다. */
        suspend fun forStage(worlds: Worlds, stage: Stage): ProofEngine {
            val engine = if (supports(stage)) RewritingEngine(worlds) else ScriptedEngine.forStages(listOf(stage.id))
            engine.start(worlds.contentVersion)
            return engine
        }
    }

    /** Lean 오류 끝에 붙는 목표 모양. */
    private fun context(goal: Goal): String =
        (goal.hyps.map { "${it.name} : ${it.type}" } + "⊢ ${goal.target}").joinToString("\n")
}

private const val NAT_PREFIX = "MyNat."
private const val CUSTOM_PREFIX = "Garden.Custom."
private val VARIABLE = Regex("(?<![\\p{L}\\p{Nd}\\p{Nl}\\p{No}_.«])[a-zA-Z][0-9']*(?![\\p{L}\\p{Nd}\\p{Nl}\\p{No}_»])")
private val NAME = Regex("[\\p{L}_«][\\p{L}\\p{Nd}\\p{Nl}\\p{No}_.'«»]*")
