package org.comseung.mylean.core.game

import org.comseung.mylean.core.model.expr.Equation
import org.comseung.mylean.core.model.expr.shape
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TermRef
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.engine.api.EngineError
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.RecoveringProofEngine

/** 조립대 아래 한 줄. [detail] 은 Lean 원문으로, 펼쳤을 때만 보인다. */
data class ProofMessage(val text: String, val bad: Boolean = false, val detail: String? = null)

/** Lean 오류를 종류별 쉬운 문장으로 바꾼다. 문구는 화면 설계 목업을 따른다. */
object Messages {
    val PICK_TACTIC: String get() = GameText["msg.pick_tactic"]
    val PUT_CARD: String get() = GameText["msg.put_card"]
    val EMPTY_SLOT: String get() = GameText["msg.empty_slot"]

    /** `exact`, `apply` 를 조립대에 올렸을 때, `intro` 를 올렸을 때. */
    val PUT_EXACT: String get() = GameText["msg.put_exact"]
    val PUT_APPLY: String get() = GameText["msg.put_apply"]
    val INTRO_READY: String get() = GameText["msg.intro_ready"]

    /** `obtain` 을 조립대에 올렸을 때(슬롯이 비었을 때와 가정이 하나뿐이라 미리 들어갔을 때), `left` 나 `right` 를 올렸을 때. */
    val PUT_OBTAIN: String get() = GameText["msg.put_obtain"]
    val OBTAIN_READY: String get() = GameText["msg.obtain_ready"]
    val SIDE_READY: String get() = GameText["msg.side_ready"]
    val SPLIT_READY: String get() = GameText["msg.split_ready"]

    /** `have` 를 조립대에 올렸을 때, 카드를 올려 칸이 생겼을 때, 칸이 다 찼을 때. */
    val PUT_HAVE: String get() = GameText["msg.put_have"]
    val HAVE_FILL: String get() = GameText["msg.have_fill"]
    val HAVE_READY: String get() = GameText["msg.have_ready"]

    /** `have` 에 카드보다 가정을 먼저 눌렀을 때, 가정 칸이 없는데 가정을 눌렀을 때, 칸이 남은 채 적용을 눌렀을 때. */
    val HAVE_CARD_FIRST: String get() = GameText["msg.have_card_first"]
    val HAVE_NO_HYP_SLOT: String get() = GameText["msg.have_no_hyp_slot"]
    val HAVE_INCOMPLETE: String get() = GameText["msg.have_incomplete"]

    /** `set` 을 조립대에 올렸을 때, 식을 골랐을 때, 칠판에 이름을 붙일 식이 없을 때. */
    val PUT_SET: String get() = GameText["msg.put_set"]
    fun setReady(name: String, hyp: String) = GameText["msg.set_ready", name, hyp]
    val SET_NONE: String get() = GameText["msg.set_none"]

    /** `contradiction` 을 조립대에 올렸을 때. */
    val CONTRADICTION_READY: String get() = GameText["msg.contradiction_ready"]
    val PICK_VARIABLE: String get() = GameText["msg.pick_variable"]
    val UNDONE: String get() = GameText["msg.undone"]
    val CLEARED_ALL: String get() = GameText["msg.cleared_all"]
    val NOTHING_TO_UNDO: String get() = GameText["msg.nothing_to_undo"]
    val RFL_FAILED: String get() = GameText["msg.rfl_failed"]
    val NOT_ACCEPTED: String get() = GameText["msg.not_accepted"]

    /** 이 수를 두면 증명 상태가 감당 못 하게 커질 때([StateSize]). */
    val TOO_BIG: String get() = GameText["msg.too_big"]
    val ENGINE_DOWN: String get() = GameText["msg.engine_down"]

    /**
     * 온실에서 증명은 끝났는데 카드로 등록되지 않았을 때. 흔한 까닭은 이름이다:
     * 지운 정리의 이름은 앱을 다시 켜기 전까지 Lean 안에 남아 있다.
     */
    fun customNotRegistered(error: EngineError?): String =
        if (error?.kind == ErrorKind.NAME_TAKEN) GameText["greenhouse.msg.name_taken"] else GameText["greenhouse.msg.not_registered"]

    /** `use` 카드를 눌렀는데 지금 목표가 "어떤 수가 있다" 꼴이 아닐 때. 서버가 같은 경우에 보내는 문장과 같다. */
    val USE_NO_WITNESS: String get() = GameText["msg.use_no_witness"]

    /** 값 슬롯에 빈칸이 남은 채 적용을 눌렀을 때. */
    val USE_INCOMPLETE: String get() = GameText["msg.use_incomplete"]

    /** 「정돈」을 눌렀는데 끼워 둔 카드가 하나도 없을 때. 어디서 끼우는지 알린다. */
    val TIDY_EMPTY: String get() = GameText["msg.tidy_empty"]

    /** 「정돈」을 눌렀는데 끼워 둔 카드는 있지만 이 스테이지의 손패에는 하나도 없을 때(그 판이 증명하려는 정리만 끼워 둔 때). */
    val TIDY_LATER: String get() = GameText["msg.tidy_later"]

    /** 「정돈」을 조립대에 올렸을 때. */
    fun tidyReady(count: Int) = GameText["msg.tidy_ready", count]

    /** 입문 월드의 첫 힌트에 붙는 말. 별이 깎이지 않는다는 것을 알린다. */
    val HINT_FREE: String get() = GameText["msg.hint_free"]

    /** 별이 걸린 힌트를 처음 누를 때 한 번. 이때는 힌트를 보여 주지 않는다. */
    val HINT_COST: String get() = GameText["msg.hint_cost"]

    /** 제한 모드에서 힌트를 처음 누를 때 한 번. ◆ 가 걸려 있다. */
    val RESTRICTED_HINT_COST: String get() = GameText["restricted.hint_cost"]

    /** 도전 판에서 힌트를 눌렀을 때. 도전 판은 힌트를 주지 않는다. */
    val NO_HINT_CHALLENGE: String get() = GameText["msg.no_hint_challenge"]

    /** 맞는 자리가 여러 곳일 때(자리 고르기를 배운 뒤). */
    fun pickPlace(count: Int) = GameText["msg.pick_place", count]

    /** 카드가 목표의 서로 다른 식 여러 곳에 맞을 때(자리 고르기를 배운 뒤). 고르면 그 식에 맞춰 카드에 이름이 채워진다. */
    fun pickExpression(count: Int) = GameText["msg.pick_expression", count]

    /** 위 둘과 같되 자리가 목표가 아니라 가정 [hyp] 안에 있을 때. 가정은 글씨가 작아 식 아래의 자리 단추로 고른다. */
    fun pickPlaceInHyp(count: Int, hyp: String) = GameText["msg.pick_place.hyp", count, hyp]

    /** 찾을 모양이 빈칸 하나뿐인 카드(거꾸로 쓴 add_zero)를 올렸을 때. 어느 수를 바꿀지 골라야 적용할 수 있다. */
    fun pickNumber(hyp: String?) = if (hyp == null) GameText["msg.pick_number"] else GameText["msg.pick_number.hyp", hyp]

    /** 바꿔 넣을 식에만 있는 빈칸이 남는 카드(거꾸로 쓴 mul_zero)를 올렸을 때. 그 빈칸에 넣을 수를 골라야 적용할 수 있다. */
    fun pickValue(hyp: String?) = if (hyp == null) GameText["msg.pick_value"] else GameText["msg.pick_value.hyp", hyp]

    fun pickExpressionInHyp(count: Int, hyp: String) = GameText["msg.pick_expression.hyp", count, hyp]

    /** 조립대의 카드가 이 방향으로는 맞지 않고 거꾸로는 맞을 때. */
    fun tryReverse(missing: String, present: String) = GameText["msg.try_reverse", missing, present]

    /** ← 를 켰는데 거꾸로는 맞지 않고 원래 방향으로는 맞을 때. */
    fun tryForward(missing: String, present: String) = GameText["msg.try_forward", missing, present]

    fun hint(level: Int, total: Int, text: String) = GameText["msg.hint", level, total, text]

    fun pinned(name: String) = GameText["msg.pinned", name]

    fun unpinned(name: String) = GameText["msg.unpinned", name]

    /** 이어하기로 풀던 수를 되살렸을 때. */
    fun resumed(moves: Int) = GameText["msg.resumed", moves]

    /** 저장해 둔 수 가운데 일부가 지금 콘텐츠에서는 통하지 않을 때. */
    fun resumedPartly(restored: Int, saved: Int) = GameText["msg.resumed_partly", restored, saved]

    /**
     * [command] 를 보냈더니 [error] 가 왔을 때의 문장.
     * [handCards] 는 카드 모양(`□ + 0`)을 찾는 데 쓴다.
     * [goal] 은 지금 목표의 식이다. "같지 않다" 카드를 "같다" 목표에 댔는지 알아보는 데 쓴다.
     */
    fun describe(error: EngineError, command: TacticCommand, handCards: List<HandCard>, goal: String? = null): ProofMessage {
        // 수가 틀린 것이 아니라 검사기가 멈춰서 다시 켠 것이다. "다른 수를 써 보라"고 하면 틀린 말이 된다.
        if (RecoveringProofEngine.isRestart(error)) return ProofMessage(GameText["error.engine_restarted"], bad = true, detail = error.message)
        val name = error.name ?: BACKTICKED.find(error.message)?.groupValues?.get(1)
        if (command is TacticCommand.Tidy) tidy(error, name, handCards)?.let { return ProofMessage(it, bad = true, detail = error.message) }
        // `use` 가 막힌 까닭은 서버가 플레이어에게 보일 문장으로 써서 보낸다(허용되는 연산 이름이 들어 있다).
        if (error.name == TacticDraft.USE && (error.kind == ErrorKind.VALUE_INVALID || error.kind == ErrorKind.OTHER)) {
            return ProofMessage(error.message, bad = true)
        }
        // 귀납 가정이 이미 말하고 있는 변수에 귀납법을 또 걸었다. 서버가 두지 않고 이 이름을 붙여 돌려준다(PROTOCOL.md 의 `runTactic`).
        if (error.kind == ErrorKind.OTHER && error.name == TacticDraft.INDUCTION) {
            return ProofMessage(GameText["error.induction_again"], bad = true, detail = error.message)
        }
        val text = when (error.kind) {
            ErrorKind.PARSE -> GameText["error.parse"]
            ErrorKind.UNKNOWN_NAME -> name?.let { GameText["error.unknown_name.named", it] } ?: GameText["error.unknown_name"]
            ErrorKind.CARD_NOT_OWNED -> name?.let { GameText["error.card_not_owned.named", it.substringAfterLast('.')] } ?: GameText["error.card_not_owned"]
            ErrorKind.TACTIC_LOCKED -> when {
                // `rw … at h` 를 배우기 전(함의 숲 2 앞)에 가정을 바꿔 쓰려 했다.
                name == TacticDraft.AT -> GameText["error.at_locked"]
                // `exact h (h1 h)` 처럼 이름 하나가 아닌 것을 넣었다. 택틱은 풀려 있으니 "잠겼다"고 하면 틀린 말이다.
                name != null && command.hasMoreThanOneName() -> GameText["error.one_name", name]
                name != null -> GameText["error.tactic_locked.named", name]
                else -> GameText["error.tactic_locked"]
            }
            ErrorKind.VALUE_INVALID -> GameText["error.value_invalid"]
            ErrorKind.VALUE_NEEDED -> GameText["error.value_needed"]
            ErrorKind.REWRITE_NO_MATCH -> noMatch(command, handCards)
            ErrorKind.MISMATCH -> mismatch(command, handCards, goal)
            ErrorKind.TIMEOUT -> GameText["error.timeout"]
            // 이름의 오류는 온실의 이름 칸에서만 나온다. 택틱 줄에서 볼 일은 없지만 종류는 빠짐없이 적는다.
            ErrorKind.OTHER, ErrorKind.NAME_TAKEN, ErrorKind.NAME_INVALID -> when (command) {
                TacticCommand.Rfl -> RFL_FAILED
                is TacticCommand.Intro -> GameText["error.intro_failed"]
                TacticCommand.Contradiction -> GameText["error.contradiction_failed"]
                is TacticCommand.Obtain -> GameText["error.obtain_failed"]
                is TacticCommand.Have -> GameText["error.have_failed"]
                is TacticCommand.Set -> GameText["error.set_failed"]
                TacticCommand.Left, TacticCommand.Right -> GameText["error.side_failed"]
                TacticCommand.Constructor -> GameText["error.split_failed"]
                else -> GameText["error.other"]
            }
        }
        return ProofMessage(text, bad = true, detail = error.message)
    }

    /** 「정돈」(`simp only [...]`)이 막혔을 때의 문장. 따로 할 말이 없는 종류는 null 이고 보통 문장을 쓴다. */
    private fun tidy(error: EngineError, name: String?, handCards: List<HandCard>): String? = when (error.kind) {
        ErrorKind.TACTIC_LOCKED -> GameText["error.tidy.locked"]
        ErrorKind.CARD_NOT_OWNED -> name?.substringAfterLast('.')?.let { short ->
            // 손패에는 있는데 막혔다면 슬롯에 끼우지 않은 카드다.
            if (handCards.any { it.name == short }) GameText["error.tidy.not_equipped", short] else null
        }
        ErrorKind.TIMEOUT -> GameText["error.tidy.timeout"]
        ErrorKind.OTHER -> GameText["error.tidy.no_progress"]
        else -> null
    }

    /** `exact`, `apply` 에 넣은 것의 모양이 맞지 않을 때. 무엇과 무엇이 어긋났는지는 Lean 원문(펼치면 보인다)에 있다. */
    private fun mismatch(command: TacticCommand, handCards: List<HandCard>, goal: String?): String {
        neOnEquation(command, handCards, goal)?.let { return it }
        return when (command) {
            is TacticCommand.Exact -> GameText["error.mismatch.exact", command.term.name]
            is TacticCommand.Apply -> when (val at = command.at) {
                is Location.Hyp -> GameText["error.mismatch.apply_at", command.term.name, at.name]
                Location.Goal -> GameText["error.mismatch.apply", command.term.name]
            }
            is TacticCommand.Have -> GameText["error.mismatch.have", command.head]
            else -> GameText["error.mismatch"]
        }
    }

    /**
     * "같지 않다"(`a ≠ succ a`)는 카드를 "같다"(`0 = succ 0`)는 목표에 댔을 때의 문장. 그런 수가 아니면 null.
     * 좌우를 뒤집으면 될 것처럼 보이지만 카드와 목표는 정반대의 말이라, 모양이 아니라 뜻이 어긋났다고 알려 준다.
     */
    private fun neOnEquation(command: TacticCommand, handCards: List<HandCard>, goal: String?): String? {
        val term = when (command) {
            is TacticCommand.Exact -> command.term
            is TacticCommand.Apply -> if (command.at == Location.Goal) command.term else return null
            else -> return null
        }
        if (goal == null || '=' !in goal || NOT_AN_EQUATION.any { it in goal }) return null
        val statement = handCards.firstOrNull { it.name == term.name }?.statement ?: return null
        if ('≠' !in statement || '→' in statement) return null
        return GameText["error.mismatch.ne", term.name]
    }

    /** 목표가 등식 하나가 아님을 알려 주는 기호. */
    private val NOT_AN_EQUATION = listOf("≠", "→", "∨", "∧", "∃", "≤", "∣", "∈", "⊆")

    /** `exact`, `apply`, `intro` 에 이름 하나보다 많은 것을 쓴 줄인지(`exact h2 (h1 h)`, `intro x y`). 서버는 이것도 `tactic_locked` 로 막는다. */
    private fun TacticCommand.hasMoreThanOneName(): Boolean = when (this) {
        is TacticCommand.Exact -> (term as? TermRef.Card)?.args.orEmpty().isNotEmpty()
        is TacticCommand.Apply -> (term as? TermRef.Card)?.args.orEmpty().isNotEmpty()
        is TacticCommand.Intro -> names.size > 1
        else -> false
    }

    private fun noMatch(command: TacticCommand, handCards: List<HandCard>): String {
        val rw = command as? TacticCommand.Rw
        val where = when (val at = rw?.at) {
            is Location.Hyp -> GameText["error.where.hyp", at.name]
            else -> GameText["error.where.goal"]
        }
        // 규칙이 하나일 때만 어느 카드의 모양인지 말할 수 있다.
        val rule = rw?.rules?.singleOrNull()
        val card = rule?.let { r -> handCards.firstOrNull { it.name == r.term.name } }
        val shape = card?.let {
            val eq = if (it.kind == HandCardKind.HYP) Equation.ofHyp(it.statement) else Equation.ofCard(it.statement)
            eq?.let { e -> (if (rule.reverse) e.rhs else e.lhs).shape(e.patternVars) }
        }
        // 거꾸로 쓴 add_zero 처럼 찾을 모양이 빈칸 하나뿐이면, 어디를 펼칠지 Lean 이 정할 수 없다.
        if (shape == BLANK) return GameText["error.no_match.blank"]
        return if (shape != null) GameText["error.no_match.shape", where, shape] else GameText["error.no_match", where]
    }

    private const val BLANK = "□"
    private val BACKTICKED = Regex("`([^`]+)`")
}
