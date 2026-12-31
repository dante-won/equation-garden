package org.comseung.mylean.core.game

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.comseung.mylean.core.model.stageNumber
import org.comseung.mylean.core.model.stageVersion
import org.comseung.mylean.core.model.Card
import org.comseung.mylean.core.model.CardKind
import org.comseung.mylean.core.model.Tree
import org.comseung.mylean.core.model.isDeclaredType
import org.comseung.mylean.core.model.isNumberType
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.StageKind
import org.comseung.mylean.core.model.hintFree
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.expr.Equation
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.ExprPath
import org.comseung.mylean.core.model.expr.findAll
import org.comseung.mylean.core.model.expr.findFirst
import org.comseung.mylean.core.model.expr.instantiate
import org.comseung.mylean.core.model.expr.occurrences
import org.comseung.mylean.core.model.expr.print
import org.comseung.mylean.core.model.expr.variables
import org.comseung.mylean.core.model.expr.shape
import org.comseung.mylean.core.model.progress.CustomStatus
import org.comseung.mylean.core.model.progress.CustomTheorem
import org.comseung.mylean.core.model.progress.greenhouseOrigin
import org.comseung.mylean.core.model.progress.Draft
import org.comseung.mylean.core.model.progress.Progress
import org.comseung.mylean.core.model.progress.ProgressStore
import org.comseung.mylean.core.model.progress.Restricted
import org.comseung.mylean.core.model.progress.RestrictedMark
import org.comseung.mylean.core.model.progress.SettingKeys
import org.comseung.mylean.core.model.progress.StageRecord
import org.comseung.mylean.core.model.progress.StringListCodec
import org.comseung.mylean.core.model.tactic.IffSide
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.RwRule
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.model.tactic.TermRef
import org.comseung.mylean.core.model.tactic.render
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.Chips
import org.comseung.mylean.engine.api.EngineError
import org.comseung.mylean.engine.api.EngineException
import org.comseung.mylean.engine.api.ExprNode
import org.comseung.mylean.engine.api.Goal
import org.comseung.mylean.engine.api.OpenLevel
import org.comseung.mylean.engine.api.PreviewResult
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.api.ProofRules
import org.comseung.mylean.engine.api.ProofState
import org.comseung.mylean.engine.api.RegisterResult
import org.comseung.mylean.engine.api.SetChoice
import org.comseung.mylean.engine.api.StateId
import org.comseung.mylean.engine.api.TacticResult
import org.comseung.mylean.engine.api.TheoremSource
import org.comseung.mylean.engine.api.UseOp
import org.comseung.mylean.engine.api.Witness

/**
 * [stage] 에서 처음 쓸 수 있게 된 택틱 카드: 콘텐츠 순서로 앞선 어느 판의 `tactics` 에도 없던 것.
 * 진행 기록이 아니라 콘텐츠만 보므로 판을 다시 열어도 같다.
 */
fun newTacticsOf(worlds: Worlds, stage: Stage): Set<String> {
    val before = HashSet<String>()
    for (earlier in worlds.stages) {
        if (earlier.id == stage.id) break
        before += earlier.tactics
    }
    return stage.tactics.filterNot { it in before }.toSet()
}

/**
 * 택틱 줄의 버튼 하나. 스테이지가 허용하지 않으면 잠겨 보인다. [label] 은 버튼에 적는 글자다.
 * [dim] 은 가진 카드지만 지금 목표에는 쓸 곳이 없다는 뜻이다(`use` 인데 목표가 수를 묻지 않을 때).
 * 흐리게 보이고, 누르면 조립대에 오르는 대신 까닭을 한 줄로 알린다.
 */
data class TacticButton(val name: String, val locked: Boolean = false, val label: String = name, val dim: Boolean = false)

/** `use` 의 값이 완성됐을 때 엔진이 알려 준, 적용하면 바뀔 목표. [line] 은 물어본 줄이다. */
data class UsePreview(val line: String, val target: String, val tree: ExprNode? = null)

/**
 * `have` 의 칸이 다 찼을 때 엔진이 알려 준 것. [line] 은 물어본 줄이다.
 * 통하면 생길 가정의 이름과 식([type])이고, 통하지 않으면 [problem] 에 까닭이 있다.
 */
data class HavePreview(val line: String, val name: String, val type: String = "", val tree: ExprNode? = null, val problem: ProofMessage? = null)

/** 클리어 화면에 필요한 것. */
data class ClearResult(
    /** 이 판에서 받은 별: 힌트 없이 풀었으면 1, 아니면 0. 입문 월드는 힌트를 봐도 1. */
    val stars: Int,
    val moves: Int,
    val par: Int,
    val hintUsed: Boolean,
    /** 새로 받은 정리 카드. 연습이 아닌 대부분의 스테이지에서 한 장. */
    val rewards: List<Card>,
    /**
     * 처음 깬 판에서 새로 얻은 카드. 클리어 화면이 카드를 크게 뒤집어 보이며 소개한다.
     * 이미 깬 판을 다시 풀었으면 비어 있다([rewards] 는 그대로 있다).
     */
    val newCards: List<Card> = emptyList(),
    /** 다음 스테이지: 같은 월드의 다음 판, 월드의 마지막이면 이 판이 연 월드의 첫 판. 표 월드에서는 표의 순서로 다음에 오는 못 깬 판. 없으면 null. */
    val next: Stage?,
    /** 처음 깨서 월드의 본편이 끝났다. 클리어 화면은 다음 판으로 바로 넘기지 않고 정원으로 돌려보낸다. */
    val worldDone: Boolean = false,
    /** 처음 깨서 새 월드가 열렸다. */
    val opensWorld: Boolean = false,
    /** 이 판이 속한 월드의 이름. 월드를 끝낸 클리어 화면이 "○○ 월드 완료"라고 적는다. */
    val worldName: String = "",
    /** [opensWorld] 일 때 새로 열린 월드들의 이름. */
    val openedWorlds: List<String> = emptyList(),
    /** [next] 가 다른 월드의 판이면 그 월드의 이름. 클리어 화면의 단추가 "다음 판"이 아니라 "다음 월드"라고 적는다. 같은 월드면 null. */
    val nextWorld: String? = null,
    /** 처음 보스를 깨서 이 월드의 도전 판이 열렸다. */
    val opensChallenge: Boolean = false,
    /** 처음 깨서 「정돈」을 얻었다(덧셈 보스). 클리어 화면이 따로 적어 준다. 모르고 지나가면 끝까지 모르는 기능이다. */
    val tidyGained: Boolean = false,
    /**
     * 온실에서 증명을 끝내 카드가 된 내 정리. 판이 아니라 내 정리를 증명한 것이면 이것만 있고,
     * 클리어 화면은 별과 다음 판 대신 이 카드를 보여 준다.
     */
    val custom: Card? = null,
    /**
     * 제한 모드로 깼을 때 이번 판이 받은 표시: 힌트 없이 기준 수 이하면 [RestrictedMark.PAR], 아니면 [RestrictedMark.CLEARED].
     * 보통 모드면 null 이다.
     */
    val restricted: RestrictedMark? = null,
    /** 표 월드(자연수+)의 판을 깼다. "표로 돌아가기" 단추가 나온다. 못 깬 판이 남았으면 [next] 가 그 판이다. */
    val board: Boolean = false,
) {
    /** "4수 · 힌트 없이". 기준 수는 판을 고를 때만 보이고 여기에는 적지 않는다. 제한 모드에서는 "8수 · 기준 8수". */
    val summary: String
        get() = if (restricted != null) GameText["restricted.summary", moves, par] else GameText[
            when {
                !hintUsed -> "proof.summary.no_hint"
                stars > 0 -> "proof.summary.hint_free"
                else -> "proof.summary.hint_used"
            },
            moves,
        ]

    /** 제한 모드의 클리어 화면 제목: "기준 수 달성!" 또는 "제한 모드 클리어". 보통 모드면 null. */
    val restrictedTitle: String?
        get() = when (restricted) {
            null, RestrictedMark.NONE -> null
            RestrictedMark.PAR -> GameText["restricted.clear.par"]
            RestrictedMark.CLEARED -> GameText["restricted.clear.done"]
        }

    /** 제한 모드의 클리어 화면에 덧붙이는 한 줄: 기준보다 짧았다, 힌트를 썼다, 기준을 넘었다. 없으면 null. */
    val restrictedNote: String?
        get() = when (restricted) {
            null, RestrictedMark.NONE -> null
            RestrictedMark.PAR -> if (moves < par) GameText["restricted.clear.under"] else null
            RestrictedMark.CLEARED -> GameText[if (hintUsed) "restricted.clear.hint" else "restricted.clear.over", par]
        }
}

/** 증명 화면이 그리는 모든 것. 화면은 이 값만 보고, 바꾸는 일은 [ProofSession] 의 함수로만 한다. */
data class ProofUiState(
    val stage: Stage,
    /** 이 판에서 쓸 수 있는 택틱: 판이 허용하는 것에 플레이어가 풀어 둔 것을 더한 것. */
    val allowed: List<String> = stage.tactics,
    /** 제목 아래 작은 글씨: "덧셈 월드 · 1" */
    val subtitle: String,
    /**
     * 이 판이 새 월드의 첫 판이면 그 월드의 이름. 화면이 들어올 때 "새 월드" 이름표를 잠깐 띄운다.
     * 맨 처음 월드(여는 조건이 없는 입문)와 온실의 내 정리에서는 null 이다.
     */
    val worldEntry: String? = null,
    /** 클리어 화면 카드의 출신 표시: "덧셈 1". 카드 띠의 출신 표시와 같은 모양이다. */
    val originLabel: String = "",
    val loading: Boolean = true,
    /** 남은 목표. 택틱은 첫 목표에 적용된다. */
    val goals: List<Goal> = emptyList(),
    /** 이미 닫은 목표 수. 목표 탭의 체크 표시에 쓴다. */
    val closedGoals: Int = 0,
    /** 지금까지 둔 수, Lean 에 보낸 문자열 그대로. 저장과 카드 뒷면에 쓰는 것도 이것이다. */
    val log: List<String> = emptyList(),
    val draft: TacticDraft = TacticDraft.EMPTY,
    /** 입력창의 글자. 카드로 조립하면 [TacticDraft.toLean] 이 찍히고, 치면 친 그대로다. */
    val input: String = "",
    val message: ProofMessage? = null,
    /** 지금 보고 있는 힌트 단계. 0 이면 아직 보지 않았다. 수를 두거나 물러도 그대로 남고, 끝까지 본 뒤 한 번 더 누르면 1로 돌아간다. */
    val hintLevel: Int = 0,
    /**
     * 지금 단계의 힌트 글. 메시지 줄([message])과 따로 있어서, 수를 둬도, 틀린 수의 까닭이 떠도 지워지지 않는다.
     * 화면은 위쪽 줄 아래의 힌트 띠에 보이고, 띠는 접었다 펼 수 있다.
     */
    val hintText: String? = null,
    val hintUsed: Boolean = false,
    /** 힌트를 주지 않는 판: 월드에 딸린 도전 판. 표 월드(자연수+)의 판은 도전 판이어도 힌트를 준다. */
    val hintsClosed: Boolean = stage.kind == StageKind.CHALLENGE,
    val tactics: List<TacticButton> = emptyList(),
    /** 첫 목표의 변수. `induction` 이나 `cases` 를 고르면 조립대에 선택지로 나온다. */
    val variables: List<String> = emptyList(),
    /** `cases` 로 가를 수 있는 "또는" 가정의 이름. 그 수(`cases h`)를 배우기 전에는 비어 있다. 조립대에 변수 뒤로 이어 나온다. */
    val caseHyps: List<String> = emptyList(),
    /** `rw` 의 대상으로 고를 수 있는 가정 이름. `rw … at` 을 배우기 전에는 비어 있다. */
    val targets: List<String> = emptyList(),
    /** `apply` 를 댈 수 있는 가정 이름(`apply c at h`). `apply` 를 배우기 전에는 비어 있다. */
    val applyTargets: List<String> = emptyList(),
    val tabs: List<HandTab> = emptyList(),
    val selectedTab: String = Hand.HERE,
    /** 조립대의 카드가 바꿔 쓸 첫 자리. [highlights] 의 첫 것. */
    val highlight: ExprPath? = null,
    /**
     * 조립대의 `rw` 가 바꿀 자리 전부. 자리를 골랐으면(`nth_rw`) 그 한 곳만.
     * Lean 처럼 처음 맞는 곳에서 빈칸이 정해지고, 그와 같은 식이 모두 바뀐다.
     *
     * 자리는 글자 범위가 아니라 식 트리 안의 길([ExprPath], 프로토콜의 `path`)이다. 화면은 표기마다 글자 수가 달라서,
     * 그리는 쪽이 [Board.expr] 로 같은 트리를 얻어 적은 뒤 그 글 안의 범위를 찾는다.
     */
    val highlights: List<ExprPath> = emptyList(),
    /**
     * 목표의 자리를 탭해 고를 수 있는지. `nth_rw` 를 배운 뒤(덧셈 4부터) 두 경우에 켜진다.
     * 같은 식이 여러 곳이면 한 곳만 바꾸는 `nth_rw n [...]` 를, 카드가 서로 다른 식 여러 곳에 맞으면
     * 고른 식에 맞춰 인자를 채운 `rw [add_comm b c]` 를 만든다. 어느 쪽인지는 [placesByArgs].
     */
    val placesPickable: Boolean = false,
    /** 고를 수 있는 자리 전부(고르기 전과 같은 목록). [placesPickable] 일 때만 채운다. */
    val places: List<ExprPath> = emptyList(),
    /** 자리를 고르면 카드에 인자가 채워지는지(카드가 서로 다른 식 여러 곳에 맞을 때). */
    val placesByArgs: Boolean = false,
    /** 지금 고른 자리([places] 의 번호). 고르지 않았으면 null. */
    val pickedPlace: Int? = null,
    /**
     * [highlights] 와 [places] 가 어느 식 안의 자리인지: 목표, 또는 조립대의 `rw` 가 향한 가정(`rw … at h`).
     * 가정이면 자리는 그 가정의 식 안의 것이고, 화면은 그 가정의 칩에 칠한다.
     */
    val placesAt: Location = Location.Goal,
    /** 이 스테이지에서 처음 받는 규칙 카드와 택틱 카드. 설명 카드로 한 번 보여 주고 [ProofSession.dismissIntro] 로 닫는다. */
    val intro: List<Card> = emptyList(),
    /** [intro] 가 처음 받는 설명이 아니라 "설명" 단추로 다시 연 것인지. 제목만 달라진다. */
    val introReview: Boolean = false,
    /** 이 판에서 설명을 다시 열 수 있는지(입문 월드). 화면은 위쪽 줄에 "설명" 단추를 둔다. */
    val canReview: Boolean = false,
    val bar: List<BarKey> = CommandBar.symbols,
    val canUndo: Boolean = false,
    val busy: Boolean = false,
    val clear: ClearResult? = null,
    /** 서랍에 고정한 카드의 [HandCard.key]. 스테이지가 달라도 같은 목록이다. */
    val pinned: Set<String> = emptySet(),
    /** 손패 전체 장수(가정 포함). 서랍 손잡이에 "전체 33장" 으로 나온다. */
    val handSize: Int = 0,
    /** 펼친 카드 서랍. 접혀 있으면 null. */
    val drawer: DrawerView? = null,
    /** 이어하기로 되살린 수의 개수. 처음부터 시작했으면 0. */
    val resumedMoves: Int = 0,
    /** 「정돈」에 장착한 카드 가운데 이 스테이지에서 쓸 수 있는 것. 「정돈」이 아직 없으면 [TidyKit.NONE]. */
    val tidy: TidyKit = TidyKit.NONE,
    /** `use` 의 값으로 마지막에 받은 미리보기. 화면은 [usePreview] 를 본다. */
    val preview: UsePreview? = null,
    /** `have` 의 줄로 마지막에 받은 미리보기. 화면은 [havePreview] 를 본다. */
    val haveAnswer: HavePreview? = null,
    /**
     * 이 판에서 처음 생긴 택틱 단추([tactics] 의 이름). 택틱 줄은 단추가 많으면 가로로 밀리므로,
     * 화면은 판을 열 때 이 단추가 보이는 곳까지 줄을 밀어 둔다. 새로 배운 것이 화면 밖에 숨어 있지 않게 하려는 것이다.
     */
    val newTactics: Set<String> = emptySet(),
    /** `set` 의 버블에서 "더 보기"를 눌러, 먼저 보여 주는 것 말고 나머지 식도 펼쳤는지. */
    val setMore: Boolean = false,
    /** 제한 모드로 연 판인지. 화면은 위쪽에 이름표와 "3 / 8수" 를 적는다. */
    val restricted: Boolean = false,
) {
    /**
     * 첫 목표가 "어떤 수가 있다" 꼴일 때 엔진이 준 것: 빈칸이 있는 식과 칩 목록.
     * null 이면 지금은 `use` 를 쓸 곳이 없다. 무엇이 그런 목표인지 앱은 따지지 않는다.
     */
    val witness: Witness? get() = goals.firstOrNull()?.witness

    /** 조립대에 `use` 카드가 올라와 있는지. 그동안 목표 아래에 빈칸 식이, 조립대에 칩이 보인다. */
    val using: Boolean get() = draft.tactic == TacticDraft.USE && witness != null

    /** 조립대의 값을 적용하면 바뀔 목표. 값이 완성됐고 엔진의 답이 그 값에 대한 것일 때만 있다. */
    val usePreview: UsePreview? get() = preview?.takeIf { using && draft.toCommand() != null && it.line == draft.toLean() }

    /** 조립대에 `have` 카드가 올라와 있는지. */
    val having: Boolean get() = draft.tactic == TacticDraft.HAVE

    /** `have` 의 수 칸에 쓸 칩. 엔진이 목표에 붙여 준 것이다. */
    val chips: Chips? get() = goals.firstOrNull()?.chips

    /** 조립대의 `have` 를 적용하면 생길 가정(또는 안 되는 까닭). 칸이 다 찼고 엔진의 답이 그 줄에 대한 것일 때만 있다. */
    val havePreview: HavePreview? get() = haveAnswer?.takeIf { having && draft.toCommand() != null && it.line == draft.toLean() }

    /** 조립대에 `set` 이 올라와 있는지. 그동안 칠판 아래에 이름을 붙일 식의 버블이 보인다. */
    val naming: Boolean get() = draft.tactic == TacticDraft.SET

    /** 지금 칠판에서 이름을 붙일 수 있는 식 전부. 엔진이 첫 목표에 붙여 준 것이고 차례도 그대로다. */
    val setAll: List<SetChoice> get() = goals.firstOrNull()?.names.orEmpty()

    /**
     * 지금 버블로 보이는 식. 처음에는 엔진이 먼저 보여 주라고 한 것(두 번 넘게 나오는 큰 덩어리)만이고,
     * 그런 것이 없거나 "더 보기"를 눌렀으면 전부다. 입력줄로 고른 식은 펼치지 않았어도 보인다.
     */
    val setChoices: List<SetChoice>
        get() {
            val all = setAll
            val first = all.filter { it.top }
            return if (setMore || first.isEmpty()) all else all.filter { it.top || it.str == draft.named?.expr }
        }

    /** "더 보기" 뒤에 남은 식의 수. 0 이면 그 버블을 두지 않는다. */
    val setHidden: Int get() = setAll.size - setChoices.size

    /** 조립대의 `set` 이 고른 식. 엔진이 준 목록에 있는 것일 때만 있다. */
    val setPicked: SetChoice? get() = draft.named?.takeIf { naming }?.let { p -> setAll.firstOrNull { it.str == p.expr && it.name == p.name } }

    /**
     * 고른 식이 [at](목표, 또는 가정 하나)의 식 안에서 선 자리 전부. 화면이 그 자리를 칠한다.
     * 고르지 않았거나 그 식을 우리 트리로 옮기지 못하면 비어 있다.
     */
    fun setMarks(at: Location): List<ExprPath> {
        val picked = setPicked ?: return emptyList()
        val goal = goals.firstOrNull() ?: return emptyList()
        val subject = when (at) {
            Location.Goal -> Board.expr(goal.target, goal.tree)
            is Location.Hyp -> goal.hyps.firstOrNull { it.name == at.name }?.let { Board.expr(it.type, it.tree) }
        } ?: return emptyList()
        val part = Expr.parse(picked.str) ?: return emptyList()
        return subject.occurrences(part)
    }

    /** `cases` 의 선택지: 변수, 그 뒤에 "또는" 가정. */
    val caseChoices: List<String> get() = variables + caseHyps

    /** 지금까지 둔 수의 개수. `rw` 는 규칙 하나가 한 수다(Lean 쪽 기준 수와 같은 셈법). */
    val moves: Int get() = log.sumOf { movesOf(it) }

    /** 제한 모드의 수 세기: 기준 안이면 "3 / 8수", 넘었으면 "9수 (기준 8)". 보통 모드면 null. */
    val restrictedCount: String?
        get() = if (!restricted) null else GameText[if (moves <= stage.par) "restricted.count" else "restricted.count.over", moves, stage.par]

    val currentTab: HandTab? get() = tabs.firstOrNull { it.id == selectedTab } ?: tabs.firstOrNull()

    /** 힌트 단계 수: 스테이지의 글 힌트 셋(방향, 카드, 정답 한 수). 온실의 내 정리에는 힌트가 없어 0 이다. */
    val hintLevels: Int get() = stage.hints.size

    companion object {
        fun movesOf(line: String): Int =
            (TacticParser.parse(line) as? TacticCommand.Rw)?.rules?.size ?: 1

        /** 별은 하나다: 힌트 없이 풀면 받는다. 몇 수에 풀었는지는 보지 않는다. 입문 월드는 힌트를 봐도 받는다([hintFree]). */
        fun stars(hintUsed: Boolean): Int = if (hintUsed) 0 else 1
    }
}

/**
 * 증명 화면의 상태 기계. 스테이지 하나를 여는 동안 하나를 쓴다.
 *
 * 카드 조립이든 직접 입력이든 Lean 에 가는 것은 택틱 문자열 한 줄이고, 판정은 [ProofEngine] 이 한다.
 * 이 클래스는 조립 중인 한 수, 되돌리기 스택, 힌트와 별만 관리한다.
 * 순수 Kotlin 이라 가짜 엔진으로 끝까지 테스트할 수 있다.
 *
 * 함수들은 한 번에 하나씩 불러야 한다(화면 쪽 ViewModel 이 차례를 지킨다).
 */
class ProofSession(
    private val engine: ProofEngine,
    private val worlds: Worlds,
    private val stage: Stage,
    /** 이 스테이지의 손패. 주지 않으면 본줄기를 순서대로 깼다고 본다(`stage.cards`). */
    private val cards: List<HandCard> = Hand.cardsFor(worlds, stage),
    /** 진행 기록을 두는 곳. null 이면 아무것도 저장하지 않는다. */
    private val store: ProgressStore? = null,
    private val clock: () -> Long = ::currentTimeMillis,
    /** 「정돈」 장착. 스테이지를 여는 동안에는 바뀌지 않는다(장착은 인벤토리 탭에서 한다). */
    private val tidy: TidyKit = TidyKit.NONE,
    /**
     * 온실에서 증명하는 내 정리. 있으면 [stage] 는 그 정리를 판의 모습으로 싼 것이고([Greenhouse.stageFor]),
     * 다 풀었을 때 클리어를 기록하는 대신 엔진에 등록하고 카드로 저장한다.
     */
    private val custom: CustomTheorem? = null,
    /**
     * 이 판에서 쓸 수 있는 택틱. 주지 않으면 판이 허용하는 것(`stage.tactics`)이고,
     * 앱은 거기에 플레이어가 풀어 둔 택틱을 더해서 준다([org.comseung.mylean.core.model.progress.Progress.tacticsFor]).
     */
    private val allowed: List<String> = stage.tactics,
    /**
     * 제한 모드로 여는지(`docs/RESTRICTED-MODE-DESIGN.md`). 손패와 택틱, 「정돈」을 줄이는 것은 부르는 쪽이 하고([cards], [allowed], [tidy]),
     * 여기서는 풀던 수를 따로 두고, 깼을 때 제한 기록을 함께 남기고, 힌트의 값을 ◆ 로 알린다.
     */
    private val restricted: Boolean = false,
) {
    /** 풀던 수를 적어 두는 이름. 제한 모드의 풀던 수는 보통 모드의 것과 따로 둔다. */
    private val draftKey: String = if (restricted && custom == null) Restricted.key(stage.id) else stage.id

    private class Snapshot(val proof: ProofState, val log: List<String>, val closedGoals: Int)

    private val world = worlds.worlds.firstOrNull { it.id == stage.world }

    /** 표 월드(자연수+)의 판인지. 가르치는 카드가 없어 "이 월드" 탭을 만들지 않고, 클리어 화면의 "다음"은 표에서 아직 못 깬 다음 판이다. */
    private val board: Boolean = world?.board == true

    /** "이 월드" 탭을 만들 월드. 표 월드의 판에는 없다. */
    private val tabWorld: String? = stage.world.takeIf { !board }

    /** 처음 펴는 탭: 보통은 "이 월드", 표 월드의 판은 "전체". */
    private val firstTab: String = if (board) Hand.ALL else Hand.HERE

    private val _state = MutableStateFlow(
        ProofUiState(
            stage = stage,
            allowed = allowed,
            hintsClosed = stage.kind == StageKind.CHALLENGE && !board,
            subtitle = if (custom != null) GameText["greenhouse.proof.subtitle"]
            else GameText["proof.subtitle", world?.name ?: stage.world, if (board) org.comseung.mylean.core.game.garden.difficultyMark(stage) else worlds.stageNumber(stage.id)],
            worldEntry = world?.takeIf { custom == null && it.requires.isNotEmpty() && it.stages.firstOrNull() == stage.id }?.name,
            originLabel = if (custom != null) greenhouseOrigin(custom.namespace)
            // 표 월드의 판에는 번호가 없다. 표의 줄처럼 난이도를 적는다: `자연수+ ✦✦`.
            else GameText["origin.stage", world?.name ?: stage.world, if (board) org.comseung.mylean.core.game.garden.difficultyMark(stage) else worlds.stageNumber(stage.id)],
            // 「정돈」 단추는 슬롯을 얻은 뒤에만 택틱 줄 끝에 생긴다.
            // 함의 숲의 단추와 `use` 는 배운 뒤에만 보인다. 그 전 월드의 택틱 줄은 예전 그대로 세 장이다.
            // `use` 는 함의 숲의 단추보다 앞에 둔다. 줄 끝에 두면 새 단추가 생기는 판(부등식 4)에서 화면 밖으로 밀렸다.
            // 입문 월드에서는 단추에 하는 일을 함께 적는다("같으면 끝내기 · rfl").
            // 자연수 밖의 나무(군)에는 귀납이 없다. 거기서는 잠긴 단추로도 두지 않고 줄에서 뺀다.
            tactics = TACTIC_ROW.filter { it != TacticDraft.INDUCTION || (if (custom != null) custom.namespace == "MyNat" else worlds.handOf(stage) == Tree.NAT) }
                .map { TacticButton(it, locked = it !in allowed, label = actionLabel(stage, it)) } +
                listOfNotNull(if (TacticDraft.USE in allowed) TacticButton(TacticDraft.USE, dim = true) else null) +
                FOREST_ROW.filter { it in allowed }.map { TacticButton(it) } +
                listOfNotNull(if (tidy.owned) TacticButton(Tidy.ID, locked = tidy.locked, label = Tidy.label) else null),
            tidy = tidy,
            // "또는" 가정 가르기는 따로 된 단추가 아니라 `cases` 가 하는 일이라, 그 판에서는 `cases` 를 앞에 둔다.
            // 온실에서는 새로 배우는 택틱이 없다. 가진 것을 그대로 쓴다.
            newTactics = if (custom != null) emptySet()
            else newTacticsOf(worlds, stage).map { if (it == TacticDraft.CASES_OR || it == TacticDraft.CASES_AND) TacticDraft.CASES else it }.toSet(),
            canReview = stage.world == INTRO_WORLD,
            restricted = restricted && custom == null,
        ),
    )

    /** 입문 월드에서는 힌트를 써도 별을 받는다. 온실에는 별이 없으니 힌트에 값도 없다. */
    private val hintFree = stage.hintFree || custom != null

    /** 제한 모드에서는 어느 판이든 힌트가 ◆ 를 막는다(입문 월드도). 그 안내를 따로 한 번 한다. */
    private val hintCostsMark = restricted && custom == null

    /** "힌트를 보면 이 판의 별을 받지 못한다"는 안내를 이미 봤는지. 저장소가 없으면(테스트, 미리보기) 본 것으로 친다. */
    private var hintCostSeen = true
    val state: StateFlow<ProofUiState> = _state.asStateFlow()

    private var proof: ProofState? = null
    private val history = ArrayList<Snapshot>()
    private val issued = ArrayList<StateId>()

    /** 펼친 서랍의 찾는 글자와 거르개. 접혀 있으면 null. */
    private var drawerState: DrawerState? = null

    /**
     * 스테이지를 연다. 처음 들어올 때는 [resume] 을 켜서 풀던 수를 되살리고,
     * "다시 하기"에서는 끄고 불러 저장해 둔 수를 버리고 처음부터 시작한다.
     */
    suspend fun open(resume: Boolean = false) {
        release()
        history.clear()
        drawerState = null
        val pinned = StringListCodec.decode(stored { it.setting(SettingKeys.PINNED_CARDS) }).toSet()
        introduced = StringListCodec.decode(stored { it.setting(SettingKeys.INTRODUCED_CARDS) }).toSet()
        hintCostSeen = store == null ||
            stored { it.setting(if (hintCostsMark) SettingKeys.RESTRICTED_HINT_COST_SEEN else SettingKeys.HINT_COST_SEEN) } != null
        _state.value = _state.value.copy(
            loading = true, log = emptyList(), closedGoals = 0, draft = TacticDraft.EMPTY, input = "",
            message = null, hintLevel = 0, hintText = null, hintUsed = false, clear = null, selectedTab = firstTab,
            pinned = pinned, drawer = null, resumedMoves = 0, intro = introFor(), introReview = false,
        )
        val result = guarded {
            // 장착한 카드만 `simp only` 에 쓸 수 있다. 빈 목록이면 서버가 `simp only` 를 잠근다.
            val rules = rules()
            if (custom != null) engine.openLevel(OpenLevel(statement = custom.statement, cards = rules.cards, tactics = rules.tactics, tidy = rules.tidy))
            else engine.openLevel(OpenLevel(theorem = stage.theorem, cards = rules.cards, tactics = rules.tactics, tidy = rules.tidy))
        }
        when (result) {
            is TacticResult.Success -> {
                issued.add(result.state.id)
                proof = result.state
                val saved = if (resume) stored { it.draft(draftKey) }?.let { cutAtUnfinishedReplay(it) } else null
                if (saved == null) {
                    if (!resume) {
                        stored { it.clearDraft(draftKey) }
                        clearReplayMark()
                    }
                    show(result.state, _state.value.copy(loading = false))
                } else {
                    replay(result.state, saved)
                }
            }
            is TacticResult.Failure -> _state.value = _state.value.copy(
                loading = false,
                message = ProofMessage(GameText["proof.open_failed"], bad = true, detail = result.error.message),
            )
            null -> _state.value = _state.value.copy(loading = false)
        }
    }

    /**
     * 잠긴 택틱 [name] 을 왜 못 쓰는지 한 줄로: 아직 안 나온 택틱이면 어느 월드 몇 번 판에서 열리는지,
     * 이미 배운 택틱이면 이 판에서는 쓰지 않는다는 것. 콘텐츠의 순서에서 그 택틱을 처음 허용하는 판이 여는 판이다.
     */
    private fun lockedMessage(name: String): ProofMessage {
        val label = name
        val stages = worlds.stages
        val opens = stages.indexOfFirst { name in it.tactics }
        val here = stages.indexOfFirst { it.id == stage.id }
        if (opens < 0 || (here >= 0 && opens <= here) || custom != null) {
            return ProofMessage(GameText["error.tactic_locked.named", label], bad = true)
        }
        val at = stages[opens]
        val worldName = worlds.worlds.firstOrNull { it.id == at.world }?.name ?: at.world
        return ProofMessage(GameText["tactic.opens_at", label, worldName, worlds.stageNumber(at.id)], bad = true)
    }

    /** 택틱 카드를 누른다. 같은 카드를 다시 누르면 조립대를 비운다. 잠긴 카드는 어디서 열리는지만 알린다. */
    fun selectTactic(name: String) {
        val s = _state.value
        if (s.tactics.any { it.name == name && it.locked } && name != Tidy.ID) {
            _state.value = s.copy(message = lockedMessage(name))
            return
        }
        if (s.tactics.none { it.name == name && !it.locked }) return
        if (name == Tidy.ID && s.draft.tactic != name && tidy.cards.isEmpty()) {
            // 쓸 카드가 없으면 만들 줄이 없다. 조립대는 그대로 두고 어디서 끼우는지(끼워 둔 것이 여기서 안 되면 그 까닭을) 알린다.
            _state.value = s.copy(message = ProofMessage(tidy.emptyMessage))
            return
        }
        if (name == TacticDraft.USE && s.draft.tactic != name && s.witness == null) {
            // 목표가 수를 묻지 않는다. 그런지 아닌지는 엔진이 목표에 붙여 준 것으로만 안다.
            _state.value = s.copy(message = ProofMessage(Messages.USE_NO_WITNESS))
            return
        }
        if (name == TacticDraft.SET && s.draft.tactic != name && s.setAll.isEmpty()) {
            // 칠판에 글자 하나보다 긴 식이 없다. 무엇에 이름을 붙일 수 있는지는 엔진이 목표에 붙여 준 것으로만 안다.
            _state.value = s.copy(message = ProofMessage(Messages.SET_NONE))
            return
        }
        val draft = when {
            s.draft.tactic == name -> TacticDraft.EMPTY
            // 고를 식이 하나뿐이면 미리 골라 둔다.
            name == TacticDraft.SET -> TacticDraft(tactic = name, named = s.setAll.singleOrNull()?.let { SetPick(it.name, it.str, it.hyp) })
            name == TacticDraft.USE -> TacticDraft(tactic = name, value = UseValue())
            name == Tidy.ID -> TacticDraft(tactic = name, equipped = tidy.cards.map { it.name })
            // 꺼낼 가정이 하나뿐이면 슬롯에 미리 넣어 둔다. 맞는 가정인지는 Lean 이 판정한다.
            name == TacticDraft.OBTAIN -> TacticDraft(tactic = name, term = propHyps(s.goals.firstOrNull()).singleOrNull()?.let { TermRef.Hyp(it) })
            else -> TacticDraft(tactic = name)
        }
        val message = when (draft.tactic) {
            TacticDraft.RW -> ProofMessage(Messages.PUT_CARD)
            TacticDraft.EXACT -> ProofMessage(Messages.PUT_EXACT)
            TacticDraft.APPLY -> ProofMessage(Messages.PUT_APPLY)
            TacticDraft.INTRO -> ProofMessage(Messages.INTRO_READY)
            TacticDraft.CONTRADICTION -> ProofMessage(Messages.CONTRADICTION_READY)
            TacticDraft.OBTAIN -> ProofMessage(if (draft.term == null) Messages.PUT_OBTAIN else Messages.OBTAIN_READY)
            TacticDraft.HAVE -> ProofMessage(Messages.PUT_HAVE)
            TacticDraft.SET -> ProofMessage(draft.named?.let { Messages.setReady(it.name, it.hyp) } ?: Messages.PUT_SET)
            TacticDraft.LEFT, TacticDraft.RIGHT -> ProofMessage(Messages.SIDE_READY)
            TacticDraft.CONSTRUCTOR -> ProofMessage(Messages.SPLIT_READY)
            TacticDraft.TIDY -> ProofMessage(Messages.tidyReady(draft.equipped.size))
            else -> null
        }
        setDraft(draft, message)
    }

    /** 조립대의 × : 고른 택틱과 넣은 카드, 입력줄의 글자를 모두 비운다. 판의 진행(둔 수)은 그대로다. */
    fun clearDraft() {
        if (_state.value.draft == TacticDraft.EMPTY && _state.value.input.isEmpty()) return
        setDraft(TacticDraft.EMPTY, null)
    }

    /**
     * 손패 카드를 슬롯에 넣는다(끌어 놓기와 탭 모두).
     * `exact` 나 `apply` 를 골라 두었으면 그 슬롯에 들어간다. 아니면 등식은 `rw` 에,
     * 등식이 아닌 카드(화살표, ≠)는 `apply` 에(아직 못 배웠으면 `exact` 에) 올린다. 맞는지는 Lean 이 판정한다.
     */
    suspend fun putCard(card: HandCard) {
        val old = _state.value.draft
        fun unlocked(name: String) = _state.value.tactics.any { it.name == name && !it.locked }
        if (old.tactic == TacticDraft.HAVE) {
            putHaveCard(old, card)
            return
        }
        // ↔ 카드는 `apply` 에 한쪽 화살표로 들어간다. 처음에는 → 이고, 방향 토글로 ← 를 고른다.
        val side = if (card.isIff) IffSide.MP else null
        val draft = when {
            old.tactic == TacticDraft.EXACT -> old.copy(term = card.ref)
            old.tactic == TacticDraft.APPLY -> old.copy(term = card.ref, side = side?.let { old.side ?: it })
            // `obtain` 은 가정만 받는다. 다른 카드를 올리면 아래에서 그 카드에 맞는 택틱으로 바뀐다.
            old.tactic == TacticDraft.OBTAIN && card.kind == HandCardKind.HYP -> old.copy(term = card.ref)
            // `cases` 를 골라 두고 가를 수 있는 가정을 누르면 조립대의 칩을 누른 것과 같다. 택틱이 `apply` 로 바뀌지 않는다.
            old.tactic == TacticDraft.CASES && card.kind == HandCardKind.HYP && card.name in _state.value.caseHyps ->
                old.copy(variable = card.name)
            old.tactic == TacticDraft.RW && card.rewritable -> old.copy(rules = listOf(RwRule(card.ref, old.reverse)))
            // `rw` 를 못 쓰는 판에서 ↔ 카드는 `apply` 에 올린다.
            card.isIff && !unlocked(TacticDraft.RW) && unlocked(TacticDraft.APPLY) ->
                TacticDraft(tactic = TacticDraft.APPLY, term = card.ref, side = side)
            card.rewritable -> TacticDraft(tactic = TacticDraft.RW, rules = listOf(RwRule(card.ref)))
            unlocked(TacticDraft.APPLY) -> TacticDraft(tactic = TacticDraft.APPLY, term = card.ref, side = side)
            unlocked(TacticDraft.EXACT) -> TacticDraft(tactic = TacticDraft.EXACT, term = card.ref)
            else -> TacticDraft(tactic = TacticDraft.RW, rules = listOf(RwRule(card.ref)))
        }
        // 펼친 서랍에서 골랐으면 서랍은 접는다.
        drawerState = null
        setDraft(draft, null)
        refreshDrawer()
    }

    /**
     * `have` 의 조립대에 카드나 가정을 올린다. 가정은 빈 가정 칸에 앞에서부터 들어가고,
     * 카드(와, 넣을 칸이 없을 때의 화살표 가정)는 카드 자리에 올라 칸을 새로 만든다.
     */
    private suspend fun putHaveCard(old: TacticDraft, card: HandCard) {
        val s = _state.value
        val slots = old.have
        val isHyp = card.kind == HandCardKind.HYP
        val draft = when {
            isHyp && old.term != null && slots != null && slots.hyps.any { it == null } -> old.copy(have = slots.putHyp(card.name))
            isHyp && card.slots.hyps.isEmpty() && card.slots.nums.isEmpty() -> {
                // 화살표도 "모든 수에 대해"도 아닌 가정은 카드 자리에 오를 수 없다. 조립대는 그대로 두고 까닭을 알린다.
                _state.value = s.copy(message = ProofMessage(if (old.term == null) Messages.HAVE_CARD_FIRST else Messages.HAVE_NO_HYP_SLOT))
                return
            }
            else -> old.copy(
                term = card.ref,
                have = HaveSlots(HaveSlots.nextName(hypNames(s.goals.firstOrNull())), shapes = card.slots.hyps, labels = card.slots.nums, statement = if (isHyp) Hand.forallBody(card.statement) else card.statement),
            )
        }
        drawerState = null
        setDraft(draft, ProofMessage(if (draft.have?.complete == true) Messages.HAVE_READY else Messages.HAVE_FILL))
        refreshDrawer()
        previewHave()
    }

    /** `have` 의 찬 가정 칸을 눌러 비운다. */
    fun clearHaveHyp(index: Int) {
        val old = _state.value.draft
        val slots = old.have ?: return
        if (old.tactic != TacticDraft.HAVE || slots.hyps.getOrNull(index) == null) return
        setDraft(old.copy(have = slots.clearHyp(index)), ProofMessage(Messages.HAVE_FILL))
    }

    /** `have` 의 수 칸을 눌러, 연산 칩이 붙을 칸으로 삼는다. */
    fun focusHaveNum(index: Int) {
        val old = _state.value.draft
        val slots = old.have ?: return
        if (old.tactic != TacticDraft.HAVE) return
        setDraft(old.copy(have = slots.focusOn(index)), _state.value.message)
    }

    /** `have` 의 수 칸을 칩으로 바꾼다. 칸이 다 차면 미리보기를 묻는다. */
    private suspend fun editHave(change: (HaveSlots) -> HaveSlots) {
        val s = _state.value
        val old = s.draft.have ?: return
        if (s.busy || s.clear != null) return
        val next = change(old)
        if (next == old) return
        setDraft(s.draft.copy(have = next), ProofMessage(if (next.complete) Messages.HAVE_READY else Messages.HAVE_FILL))
        previewHave()
    }

    /**
     * 칸이 다 찬 `have` 를 두면 생길 가정을 엔진에 물어 둔다. 통하지 않으면 그 까닭을 둔다.
     * 맞는지 앱은 따지지 않는다. 엔진의 답을 그대로 보여 줄 뿐이다.
     */
    private suspend fun previewHave() {
        val command = _state.value.draft.toCommand() as? TacticCommand.Have ?: return
        val current = proof ?: return
        val line = command.render()
        val result = try {
            engine.preview(current.id, line)
        } catch (_: EngineException) {
            // 미리보기는 없어도 둘 수 있다. 엔진이 정말 죽었다면 적용할 때 알린다.
            return
        }
        val answer = when (result) {
            is PreviewResult.Goals -> result.goals.firstOrNull()?.hyps?.firstOrNull { it.name == command.name }
                ?.let { HavePreview(line, it.name, it.type, it.tree) }
            is PreviewResult.Failure -> HavePreview(
                line, command.name,
                problem = Messages.describe(result.error, command, Hand.hypsOf(current.goals.firstOrNull()) + cards, current.goals.firstOrNull()?.target),
            )
        } ?: return
        _state.value = _state.value.copy(haveAnswer = answer)
    }

    /**
     * `set` 의 버블에서 식 하나를 고른다([ProofUiState.setAll] 의 번호). 고른 것을 다시 누르면 고르기를 푼다.
     * 이름은 엔진이 정해 준 것을 쓴다.
     */
    fun pickSet(index: Int) {
        val s = _state.value
        if (!s.naming || s.busy || s.clear != null) return
        val choice = s.setAll.getOrNull(index) ?: return
        val pick = SetPick(choice.name, choice.str, choice.hyp)
        if (s.draft.named == pick) setDraft(s.draft.copy(named = null), ProofMessage(Messages.PUT_SET))
        else setDraft(s.draft.copy(named = pick), ProofMessage(Messages.setReady(pick.name, pick.hyp)))
    }

    /** `set` 의 "더 보기": 먼저 보여 준 것 말고 나머지 식도 버블로 편다. 한 번 더 누르면 접는다. */
    fun toggleSetMore() {
        val s = _state.value
        if (!s.naming) return
        _state.value = s.copy(setMore = !s.setMore)
    }

    /** 방향 토글. ← 이면 카드를 거꾸로 쓴다. `apply` 에 넣은 ↔ 는 ← 이면 오른쪽에서 왼쪽 화살표(`.mpr`)를 쓴다. */
    fun setReverse(reverse: Boolean) {
        val old = _state.value.draft
        if (old.tactic == TacticDraft.APPLY && old.side != null) {
            setDraft(old.copy(side = if (reverse) IffSide.MPR else IffSide.MP), _state.value.message)
            return
        }
        if (old.tactic != TacticDraft.RW || old.rules.isEmpty()) return
        setDraft(old.copy(rules = old.rules.dropLast(1) + old.rules.last().copy(reverse = reverse)), _state.value.message)
    }

    /** 대상 토글: 목표 또는 가정 하나. `rw` 와 `apply` 가 쓴다. */
    fun setTarget(at: Location) {
        val old = _state.value.draft
        if (old.tactic != TacticDraft.RW && old.tactic != TacticDraft.APPLY) return
        setDraft(old.copy(at = at), _state.value.message)
    }

    /** `induction` 이나 `cases` 의 변수를 고른다. */
    fun setVariable(name: String) {
        val old = _state.value.draft
        if (old.tactic != TacticDraft.INDUCTION && old.tactic != TacticDraft.CASES) return
        setDraft(old.copy(variable = name), null)
    }

    /** `use` 의 재료 칩(변수나 숫자)을 누른다. 값 슬롯의 빈칸에 들어간다. */
    suspend fun useAtom(text: String) =
        if (_state.value.having) editHave { it.atom(text) } else editValue { it.atom(text) }

    /** `use` 의 연산 칩을 누른다. 어떤 칩이 있고 어떻게 놓이는지는 엔진이 준 그대로다. */
    suspend fun useOp(op: UseOp) =
        if (_state.value.having) editHave { if (op.isPrefix) it.prefix(op.text) else if (op.isPostfix) it.postfix(op.text) else if (op.isSign) it.sign(op.text) else it.infix(op.text) }
        else editValue { if (op.isPrefix) it.prefix(op.text) else if (op.isPostfix) it.postfix(op.text) else if (op.isSign) it.sign(op.text) else it.infix(op.text) }

    /** `use` 의 ⌫ : 칩 하나를 누르기 전으로 돌아간다. */
    suspend fun useBack() = if (_state.value.having) editHave { it.back() } else editValue { it.back() }

    /**
     * 값 슬롯을 바꾼다. 빈칸이 없어지면 그 값을 넣었을 때의 목표를 엔진에 물어 미리보기로 둔다.
     * 맞는 값인지는 말하지 않는다. 엔진이 답한 목표를 그대로 보여 줄 뿐이다.
     */
    private suspend fun editValue(change: (UseValue) -> UseValue) {
        val s = _state.value
        val old = s.draft.value ?: return
        if (!s.using || s.busy || s.clear != null) return
        val next = change(old)
        if (next == old) return
        setDraft(s.draft.copy(value = next), null)
        val line = _state.value.draft.toCommand()?.render() ?: return
        val current = proof ?: return
        val result = try {
            engine.preview(current.id, line)
        } catch (_: EngineException) {
            // 미리보기는 없어도 둘 수 있다. 엔진이 정말 죽었다면 적용할 때 알린다.
            return
        }
        val goal = (result as? PreviewResult.Goals)?.goals?.firstOrNull() ?: return
        _state.value = _state.value.copy(preview = UsePreview(line, goal.target, goal.tree))
    }

    /** 입력창의 글자가 바뀌었다. 조립대가 따라 바뀐다. */
    fun onInputChanged(text: String) {
        val s = _state.value
        // 자리를 고른 뒤 입력창이 같은 글자를 다시 알려 와도 고르기를 풀지 않는다.
        if (text == s.input && s.draft != TacticDraft.EMPTY) return
        unpicked = null
        val draft = TacticDraft.from(TacticParser.parse(text, hypNames(s.goals.firstOrNull())))
        _state.value = withPlaces(s.copy(draft = draft, input = text, bar = barFor(text, s.goals.firstOrNull())))
    }

    /** 기호 키나 자동완성 후보를 눌렀다. */
    fun insert(key: BarKey) = onInputChanged(_state.value.input + key.insert)

    /** 입력창에서 실행(⏎). */
    suspend fun submit(text: String) {
        if (text.isBlank()) return
        onInputChanged(text)
        apply()
    }

    /** 조립대의 한 수를 Lean 에 보낸다. 통과하면 새 목표, 아니면 목표는 그대로 두고 이유 한 문장. */
    suspend fun apply() {
        val s = _state.value
        val current = proof ?: return
        if (s.clear != null || s.busy) return
        val command = s.draft.toCommand()
        if (command == null) {
            val text = when (s.draft.tactic) {
                TacticDraft.RW, TacticDraft.EXACT, TacticDraft.APPLY, TacticDraft.OBTAIN -> Messages.EMPTY_SLOT
                TacticDraft.INDUCTION, TacticDraft.CASES -> Messages.PICK_VARIABLE
                TacticDraft.TIDY -> tidy.emptyMessage
                TacticDraft.USE -> Messages.USE_INCOMPLETE
                TacticDraft.HAVE -> if (s.draft.term == null) Messages.PUT_HAVE else Messages.HAVE_INCOMPLETE
                TacticDraft.SET -> Messages.PUT_SET
                else -> Messages.PICK_TACTIC
            }
            _state.value = s.copy(message = ProofMessage(text, bad = s.draft.tactic != null))
            return
        }
        val line = command.render()
        _state.value = s.copy(busy = true)
        val result = guarded { engine.runTactic(current.id, line) }
        when (result) {
            is TacticResult.Failure -> _state.value = _state.value.copy(
                busy = false,
                // 직접 친 줄의 택틱이 이 판에서 잠겼으면, 단추를 눌렀을 때처럼 어디서 열리는지 알린다.
                message = result.error.takeIf { it.kind == ErrorKind.TACTIC_LOCKED }?.name
                    ?.takeIf { n -> n != Tidy.ID && s.tactics.any { it.name == n && it.locked } }?.let(::lockedMessage)
                    ?: Messages.describe(result.error, command, Hand.hypsOf(current.goals.firstOrNull()) + cards, current.goals.firstOrNull()?.target),
            )
            is TacticResult.Success -> if (StateSize.tooBig(result.state)) {
                // 같은 수를 거듭 두어(귀납법 위에 또 귀납법) 식이 끝없이 커지는 것을 막는다. 저장도 하지 않는다.
                issued.add(result.state.id)
                _state.value = _state.value.copy(busy = false, message = ProofMessage(Messages.TOO_BIG, bad = true))
            } else {
                issued.add(result.state.id)
                history.add(Snapshot(current, s.log, s.closedGoals))
                proof = result.state
                val closed = (current.goals.size - result.state.goals.size).coerceAtLeast(0)
                val log = s.log + line
                // 화면을 바꾸기 전에 먼저 적어 둔다. 이 직후에 앱이 죽어도 같은 수에서 이어진다.
                when {
                    !result.state.solved -> saveDraft(log, s.hintUsed)
                    custom != null -> registerCustom(custom, log, s.hintUsed)
                    else -> saveClear(log, s.hintUsed)
                }
                drawerState = null
                show(
                    result.state,
                    _state.value.copy(
                        busy = false, log = log, closedGoals = s.closedGoals + closed,
                        // 본 힌트는 수를 둬도 남는다. 힌트는 판 전체에 대한 것이라 다음 수에서도 읽을 일이 있다.
                        draft = TacticDraft.EMPTY, input = "", message = null,
                    ),
                )
            }
            null -> _state.value = _state.value.copy(busy = false)
        }
    }

    /** 둔 수를 모두 지우고 처음 상태로 돌아간다. "다시 하기"와 달리 힌트를 쓴 기록은 남는다. */
    suspend fun undoAll() {
        val first = history.firstOrNull()
        if (first == null || _state.value.busy) {
            undo()
            return
        }
        history.clear()
        history.add(first)
        undo()
        // 한 수만 무른 것이 아니므로 "한 수 되돌렸어요" 대신 모두 지웠다고 알린다.
        _state.value = _state.value.copy(message = ProofMessage(Messages.CLEARED_ALL))
    }

    /** 한 수 되돌린다. Lean 의 상태는 바뀌지 않으므로 예전 번호로 돌아가기만 하면 된다. */
    suspend fun undo() {
        val s = _state.value
        if (s.busy) return
        val last = history.removeLastOrNull()
        if (last == null) {
            _state.value = s.copy(message = ProofMessage(Messages.NOTHING_TO_UNDO))
            return
        }
        proof = last.proof
        saveDraft(last.log, s.hintUsed)
        show(
            last.proof,
            s.copy(
                log = last.log, closedGoals = last.closedGoals, draft = TacticDraft.EMPTY, input = "",
                message = ProofMessage(Messages.UNDONE), clear = null,
            ),
        )
    }

    /**
     * 힌트를 한 단계 더 본다. 스테이지의 힌트 세 줄(방향, 카드, 정답 한 수)을 차례로 보여 준다.
     * 한 번이라도 쓰면 이 판의 별을 받지 못한다(입문 월드는 받는다).
     *
     * 예전에는 그 앞에 "맞는 카드 빛내기" 단계가 있었다. 서버가 정방향 수만 돌려 보아 거꾸로 쓰는 카드나
     * `have` 로 쓰는 카드를 빛내지 못했고, 그래서 틀린 길로 이끌 때가 있어 없앴다(SeungJu, 2026-12-11).
     */
    suspend fun hint() {
        val s = _state.value
        if (s.clear != null || s.loading) return
        // 도전 판은 힌트를 주지 않는다. 꼭 깨야 하는 판이 아니고, 스스로 풀어 보라고 둔 판이다. 까닭만 알리고 별에는 손대지 않는다.
        // 표 월드(자연수+)의 판은 다르다. 차례 없이 골라 푸는 곳이라 막히면 기댈 것이 힌트뿐이고, 힌트를 보고 깨면 줄에 ✓ 가 남는다.
        if (s.hintsClosed) {
            _state.value = s.copy(message = ProofMessage(Messages.NO_HINT_CHALLENGE))
            return
        }
        if (s.hintLevels == 0) return
        // 끝까지 본 뒤 한 번 더 누르면 첫 단계부터 다시 본다. 지나간 힌트를 다시 읽을 길이 이것뿐이다.
        // 띠를 닫았으면 같은 단계를 다시 펴고, 다음 단계로 넘어가지 않는다.
        val level = when {
            s.hintText == null && s.hintLevel > 0 -> s.hintLevel
            s.hintLevel >= s.hintLevels -> 1
            else -> s.hintLevel + 1
        }
        if ((!hintFree || hintCostsMark) && !s.hintUsed && !hintCostSeen) {
            // 별이 걸린 힌트를 처음 볼 때 한 번만, 보기 전에 값을 알린다. 한 번 더 누르면 본다. 제한 모드에서는 ◆ 가 걸려 있다.
            hintCostSeen = true
            stored { it.putSetting(if (hintCostsMark) SettingKeys.RESTRICTED_HINT_COST_SEEN else SettingKeys.HINT_COST_SEEN, "true") }
            _state.value = s.copy(message = ProofMessage(if (hintCostsMark) Messages.RESTRICTED_HINT_COST else Messages.HINT_COST))
            return
        }
        // 힌트를 보고 앱을 껐다 켜도 별이 돌아오지 않게, 힌트를 쓴 것도 적어 둔다.
        if (!s.hintUsed) saveDraft(s.log, hintUsed = true)
        val hint = Messages.hint(level, s.hintLevels, stage.hints[level - 1])
        // 입문 월드의 첫 힌트는 별이 깎이지 않는다는 것을 함께 알린다.
        val text = if (hintFree && !hintCostsMark && level == 1 && !s.hintUsed) hint + "\n" + Messages.HINT_FREE else hint
        // 힌트 글은 메시지 줄이 아니라 힌트 띠에 둔다. 메시지 줄은 비운다(값 안내가 남아 있으면 힌트와 겹쳐 읽힌다).
        _state.value = _state.value.copy(hintLevel = level, hintText = text, hintUsed = true, message = null)
    }

    /**
     * 힌트 띠를 닫는다. 본 단계와 별을 잃은 것은 그대로다.
     * 힌트 단추를 다시 누르면 닫은 단계를 다시 펴고, 그다음부터 한 단계씩 넘어간다.
     */
    fun closeHint() {
        val s = _state.value
        if (s.hintText == null) return
        _state.value = s.copy(hintText = null)
    }

    /** 처음 받는 카드의 설명을 닫는다. 다음에는 다시 보여 주지 않는다. */
    suspend fun dismissIntro() {
        val shown = _state.value.intro
        if (shown.isEmpty()) return
        introduced = introduced + shown.map { it.id }
        stored { it.putSetting(SettingKeys.INTRODUCED_CARDS, StringListCodec.encode(introduced.toList())) }
        _state.value = _state.value.copy(intro = emptyList(), introReview = false)
    }

    /**
     * 위쪽 줄의 "설명" 단추: 이 판에서 쓰는 택틱의 설명을 다시 연다(입문 월드).
     * 처음 뜬 설명을 놓쳤거나, 길게 누르면 다시 볼 수 있다는 것을 모르는 사람을 위한 길이다.
     */
    fun reviewIntro() {
        val s = _state.value
        if (!s.canReview || s.loading || s.clear != null) return
        val tactics = s.tactics.filter { !it.locked }.mapNotNull { button -> worlds.cards.firstOrNull { it.kind == CardKind.TACTIC && it.name == button.name && it.about.isNotBlank() } }
        val reverse = Tips.REVERSE_ID in introduced || stage.solution.any { '←' in it }
        val cards = if (reverse) tactics + Tips.reverse else tactics
        if (cards.isNotEmpty()) _state.value = s.copy(intro = cards, introReview = true)
    }

    /**
     * 목표에서 바꿀 자리 하나를 고른다([ProofUiState.places] 의 번호, 0부터).
     * 같은 식이 여러 곳이면 `rw` 가 그 자리만 바꾸는 `nth_rw` 가 되고, 카드가 서로 다른 식에 맞으면
     * 그 식에 맞춰 카드에 인자가 채워진다(`rw [add_comm b c]`). 고른 자리를 다시 누르면 고르기를 푼다.
     */
    fun pickPlace(index: Int) {
        val s = _state.value
        val place = placeList.getOrNull(index) ?: return
        if (!s.placesPickable) return
        val base = unpicked ?: s.draft
        val next = if (s.draft == place.draft) base else place.draft
        unpicked = if (next == base) null else base
        val input = next.toLean()
        _state.value = withPlaces(s.copy(draft = next, input = input, bar = barFor(input, s.goals.firstOrNull())))
    }

    fun selectTab(id: String) {
        _state.value = _state.value.copy(selectedTab = id)
    }

    // ───────────── 카드 서랍 ─────────────

    /** 서랍을 위로 밀어 전체 목록을 편다. */
    fun openDrawer() {
        if (drawerState == null) drawerState = DrawerState()
        refreshDrawer()
    }

    fun closeDrawer() {
        drawerState = null
        refreshDrawer()
    }

    /** 이름(`comm`)이나 모양(`□ * □`)으로 찾는다. */
    fun setDrawerQuery(query: String) {
        drawerState = (drawerState ?: DrawerState()).copy(query = query)
        refreshDrawer()
    }

    /** 위쪽 거르개: 전체, 가정, 고정, 최근. */
    fun setDrawerFilter(id: String) {
        drawerState = (drawerState ?: DrawerState()).copy(filter = id)
        refreshDrawer()
    }

    /** 묶음을 접거나 편다. */
    fun toggleDrawerGroup(id: String) {
        val old = drawerState ?: DrawerState()
        drawerState = old.copy(toggled = if (id in old.toggled) old.toggled - id else old.toggled + id)
        refreshDrawer()
    }

    /** 카드를 길게 눌러 고정하거나 푼다. 가정은 스테이지마다 달라서 고정하지 않는다. */
    suspend fun togglePin(card: HandCard) {
        if (card.kind == HandCardKind.HYP) return
        val old = _state.value.pinned
        val pinned = if (card.key in old) old - card.key else old + card.key
        stored { it.putSetting(SettingKeys.PINNED_CARDS, StringListCodec.encode(pinned.toList())) }
        val s = _state.value
        val hyps = Hand.hypsOf(s.goals.firstOrNull())
        _state.value = s.copy(
            pinned = pinned,
            tabs = Hand.tabs(worlds, cards, hyps, pinned, world = tabWorld),
            // 고정 탭이 사라졌으면(마지막 카드를 풀었으면) 기본 탭으로 돌아간다.
            selectedTab = if (s.selectedTab == Hand.PINNED && cards.none { it.key in pinned }) firstTab else s.selectedTab,
            message = ProofMessage(if (card.key in pinned) Messages.pinned(card.name) else Messages.unpinned(card.name)),
        )
        refreshDrawer()
    }

    /** 스테이지를 나갈 때 Lean 의 상태를 버린다. */
    suspend fun close() {
        release()
    }

    // ───────────── 안쪽 ─────────────

    /**
     * 저장해 둔 수를 처음부터 다시 둔다. Lean 의 상태는 저장하지 않으므로 이것이 이어하기의 전부다.
     * 되돌리기 스택도 같이 쌓이므로, 이어서 한 뒤에도 한 수씩 되돌릴 수 있다.
     * 콘텐츠가 바뀌어 중간의 수가 통하지 않으면 거기까지만 되살린다.
     */
    private suspend fun replay(opened: ProofState, saved: SavedMoves) {
        var current = opened
        var log = emptyList<String>()
        var closedGoals = 0
        var stopped = false
        for ((index, line) in saved.lines.withIndex()) {
            // 이 수를 다시 두다가 앱이 죽으면 다음에 열 때 이 수 앞에서 멈춘다([cutAtUnfinishedReplay]).
            stored { it.putSetting(SettingKeys.REPLAY_IN_FLIGHT, replayMark(index)) }
            val result = guarded { engine.runTactic(current.id, line) }
            if (result !is TacticResult.Success || result.state.done || StateSize.tooBig(result.state)) {
                // 다 닫힌 상태는 클리어로 기록됐어야 하므로, 풀던 수로 남아 있으면 그 앞에서 멈춘다.
                // 감당 못 하게 커진 상태도 화면에 올리지 않는다. 그 앞까지만 되살린다.
                (result as? TacticResult.Success)?.let { issued.add(it.state.id) }
                stopped = true
                break
            }
            issued.add(result.state.id)
            history.add(Snapshot(current, log, closedGoals))
            closedGoals += (current.goals.size - result.state.goals.size).coerceAtLeast(0)
            log = log + line
            current = result.state
        }
        proof = current
        if (stopped || saved.cut > 0) saveDraft(log, saved.hintUsed)
        val message = when {
            _state.value.message?.bad == true -> _state.value.message
            stopped || saved.cut > 0 -> ProofMessage(Messages.resumedPartly(log.size, saved.lines.size + saved.cut))
            log.isNotEmpty() -> ProofMessage(Messages.resumed(log.size))
            else -> null
        }
        show(
            current,
            _state.value.copy(
                loading = false, log = log, closedGoals = closedGoals, hintUsed = saved.hintUsed,
                message = message, resumedMoves = log.size,
            ),
        )
        // 화면에 올리고 밝기까지 받은 뒤에 지운다. 되살린 상태를 그리거나 밝기를 묻다가 죽어도 다음에는 마지막 수를 잘라 낸다.
        clearReplayMark()
    }

    /** 되살릴 수. [cut] 은 지난번에 되살리다 앱이 죽어서 잘라 낸 뒤쪽 수의 개수다. */
    private class SavedMoves(val lines: List<String>, val hintUsed: Boolean, val cut: Int)

    private fun replayMark(index: Int) = "$draftKey\n$index"

    private suspend fun clearReplayMark() {
        if (stored { it.setting(SettingKeys.REPLAY_IN_FLIGHT) }.isNullOrEmpty()) return
        stored { it.putSetting(SettingKeys.REPLAY_IN_FLIGHT, "") }
    }

    /**
     * 지난번에 이 판의 수를 되살리다 끝내지 못했으면(앱이 멈추거나 죽었으면) 그때 두던 수부터 뒤를 잘라 낸다.
     * 그 수를 다시 두면 같은 일이 되풀이되어 판이 영영 열리지 않는다.
     */
    private suspend fun cutAtUnfinishedReplay(draft: Draft): SavedMoves {
        val mark = stored { it.setting(SettingKeys.REPLAY_IN_FLIGHT) }.orEmpty()
        val index = mark.substringAfter('\n', "").toIntOrNull()
        if (index == null || mark.substringBefore('\n') != draftKey || index >= draft.lines.size) {
            return SavedMoves(draft.lines, draft.hintUsed, cut = 0)
        }
        return SavedMoves(draft.lines.take(index), draft.hintUsed, cut = draft.lines.size - index)
    }

    /** 풀던 수를 적어 둔다. 둔 수도 없고 힌트도 안 썼으면 적어 둘 것이 없으니 지운다. */
    private suspend fun saveDraft(log: List<String>, hintUsed: Boolean) {
        stored {
            if (log.isEmpty() && !hintUsed) it.clearDraft(draftKey) else it.saveDraft(Draft(draftKey, log, hintUsed, clock()))
        }
    }

    /** 클리어를 기록하고 풀던 수는 지운다. */
    private suspend fun saveClear(log: List<String>, hintUsed: Boolean) {
        val moves = log.sumOf { ProofUiState.movesOf(it) }
        // 적기 전에 본다. 전에 깬 판이면 보상 카드는 이미 가진 것이라 클리어 화면이 새 카드로 소개하지 않는다.
        clearedEarlier = stored { store -> store.records().map { it.stageId }.toSet() }.orEmpty()
        clearedBefore = stage.id in clearedEarlier
        stored {
            it.recordClear(
                StageRecord(
                    stageId = stage.id,
                    moves = moves,
                    hintUsed = hintUsed,
                    script = log,
                    contentVersion = worlds.stageVersion(stage),
                    clearedAt = clock(),
                ),
            )
            // 제한 모드로 깬 것은 보통 클리어이기도 하다(위). 거기에 제한 기록을 따로 남긴다.
            if (restricted) {
                it.recordClear(Restricted.record(stage.id, stage.par, moves, hintUsed, log, worlds.stageVersion(stage), clock()))
            }
            it.clearDraft(draftKey)
        }
    }

    /** 이 세션에 건 규칙: 손패, 택틱 카드, 「정돈」에 장착한 카드. 여는 요청과 내 정리를 등록하는 요청이 같은 것을 보낸다. */
    private fun rules() = ProofRules(cards.map { it.key }, allowed, tidy.cards.map { it.key })

    /**
     * 다 푼 내 정리를 엔진에 등록하고 카드로 저장한다. 엔진은 둔 수를 같은 규칙으로 처음부터 다시 두어 본다.
     * 등록되지 않으면(같은 이름이 Lean 안에 남아 있을 때) 둔 수는 풀던 수로 남기고 까닭을 [customProblem] 에 둔다.
     */
    private suspend fun registerCustom(theorem: CustomTheorem, log: List<String>, hintUsed: Boolean) {
        customCard = null
        customProblem = null
        when (val result = guarded { engine.registerTheorem(TheoremSource(theorem.leanName, theorem.statement, log), rules()) }) {
            is RegisterResult.Registered -> {
                // 카테고리는 온실에서 고른 것을 지킨다. 서버가 다시 준 카드의 모습에는 식에서 읽은 연산이 적혀 있다.
                val face = (result.card ?: theorem.card).copy(op = theorem.category.id)
                val proved = theorem.copy(
                    status = CustomStatus.PROVED,
                    script = log,
                    card = face,
                    uses = Greenhouse.usedCards(result.uses, worlds, stored { it.customTheorems() }.orEmpty().filter { it.id != theorem.id }),
                    provedAt = clock(),
                )
                stored {
                    it.saveCustomTheorem(proved)
                    it.clearDraft(stage.id)
                }
                customCard = Card(proved.leanName, proved.name, CardKind.CUSTOM, face.statement, face.rewritable, op = face.op, slots = face.slots)
            }
            is RegisterResult.Rejected -> {
                customProblem = result.error
                saveDraft(log, hintUsed)
            }
            null -> saveDraft(log, hintUsed)
        }
    }

    /** 방금 카드가 된 내 정리. [registerCustom] 이 정하고 [show] 가 클리어 화면에 넘긴다. */
    private var customCard: Card? = null

    /** 내 정리를 등록하지 못한 까닭. */
    private var customProblem: EngineError? = null

    /** 이번에 깬 판을 전에도 깬 적이 있는지. [saveClear] 가 기록하기 직전에 정한다. */
    private var clearedBefore = false

    /** 이번 클리어를 적기 직전까지 깬 판들. [nextStage] 가 끼어든 새 판을 깬 뒤에 갈 곳을 고를 때 본다. */
    private var clearedEarlier: Set<String> = emptySet()

    /** 저장소를 쓴다. 저장이 안 되어도 증명은 계속할 수 있어야 하므로 오류는 삼키고 null 을 돌려준다. */
    private suspend fun <T> stored(block: suspend (ProgressStore) -> T): T? {
        val s = store ?: return null
        return try {
            block(s)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            storeProblem = e.message ?: e.toString()
            null
        }
    }

    /** 마지막으로 저장에 실패한 까닭. 화면의 진행 저장 경고에 쓴다. */
    var storeProblem: String? = null
        private set

    private fun refreshDrawer() {
        val s = _state.value
        _state.value = s.copy(drawer = drawerView(s.goals.firstOrNull(), s.pinned, s.log))
    }

    private fun drawerView(goal: Goal?, pinned: Set<String>, log: List<String>): DrawerView? {
        val state = drawerState ?: return null
        val hyps = Hand.hypsOf(goal)
        return Drawer.view(worlds, cards, hyps, pinned, Drawer.recentKeys(log, hyps + cards), state)
    }

    private fun setDraft(draft: TacticDraft, message: ProofMessage?) {
        val s = _state.value
        unpicked = null
        val input = draft.toLean()
        _state.value = withPlaces(
            s.copy(draft = draft, input = input, message = message, bar = barFor(input, s.goals.firstOrNull())),
        )
    }

    /** 자리를 골라 바꾼 조립대가 있으면, 고르기 전의 조립대. 자리 목록은 언제나 이것으로 계산한다. */
    private var unpicked: TacticDraft? = null

    /**
     * 클리어 화면의 "다음": 같은 월드의 다음 스테이지. 월드의 마지막이면 이 판이 연 월드(보스의 `reward.worlds`)의
     * 첫 스테이지여서, 입문 5 에서 씨앗 1 로, 씨앗 5 에서 덧셈 1 로 정원을 거치지 않고 이어 간다.
     * 연 월드가 아직 콘텐츠에 없으면(곱셈 보스가 여는 정수) null 이고 화면은 "정원으로"가 된다.
     *
     * 업데이트로 끼어든 새 판을 처음 깼을 때는 다르다. 바로 다음 판이 이미 깬 판이면 그리로 보내지 않고,
     * 이 월드에서 아직 못 깬 본줄기 판(또 다른 새 판)으로 건너뛴다. 없으면 null 이라 정원으로 돌아간다.
     * 도전 판을 깬 뒤에도 같다: 먼저 깨 둔 도전 판(1.3 의 `pow.c1`)은 지나고 남은 도전 판(`pow.c5`)으로 간다.
     */
    private fun nextStage(): Stage? {
        val ids = world?.stages.orEmpty()
        // 표 월드에는 정해진 차례가 없다. 표의 순서(쉬운 것부터)에서 이 판 뒤의 아직 못 깬 판으로 가고, 뒤에 없으면 앞에서 찾는다.
        // 다 깼으면 null 이고 "표로 돌아가기"만 남는다.
        if (board) {
            val at = ids.indexOf(stage.id)
            val id = (ids.drop(at + 1) + ids.take(at.coerceAtLeast(0))).firstOrNull { it !in clearedEarlier }
            return id?.let { next -> worlds.stages.firstOrNull { it.id == next } }
        }
        val after = ids.drop(ids.indexOf(stage.id) + 1)
        if (!clearedBefore && after.firstOrNull()?.let { it in clearedEarlier } == true) {
            return after.mapNotNull { id -> worlds.stages.firstOrNull { it.id == id } }
                .firstOrNull { (stage.kind == StageKind.CHALLENGE || it.kind != StageKind.CHALLENGE) && it.id !in clearedEarlier }
        }
        val id = after.firstOrNull()
            ?: stage.reward.worlds.firstNotNullOfOrNull { w -> worlds.worlds.firstOrNull { it.id == w }?.stages?.firstOrNull() }
        return id?.let { next -> worlds.stages.firstOrNull { it.id == next } }
    }

    private val worldStages: List<Stage>
        get() = world?.stages.orEmpty().mapNotNull { id -> worlds.stages.firstOrNull { it.id == id } }

    /** 이 판이 도전 판을 여는 판(보스)이다. 보스 뒤에 본편 판이 더 있어도(덧셈의 `add.tidy`) 도전 판은 보스가 연다. */
    private val gate: Boolean
        get() = Progress.gate(worldStages.filter { it.kind != StageKind.CHALLENGE })?.id == stage.id

    /** 이 판이 월드 본편(도전 판을 뺀 것)의 마지막 판이다. */
    private val lastMain: Boolean
        get() = worldStages.lastOrNull { it.kind != StageKind.CHALLENGE }?.id == stage.id

    /** 지금 [ProofUiState.places] 와 같은 순서의, 자리마다 고르면 될 조립대. */
    private var placeList: List<Place> = emptyList()

    /** 조립대의 `rw` 가 바꿀 자리를 다시 계산한다. 고를 수 있는 자리가 여러 곳이면 고르라고 알린다. */
    private fun withPlaces(s: ProofUiState): ProofUiState {
        val goal = s.goals.firstOrNull()
        // 고른 자리가 아직 지금 조립대와 목표에 맞는지 본다. 목표가 바뀌었거나 다른 카드를 올렸으면 버린다.
        val kept = unpicked?.let { b -> placesFor(b, goal)?.takeIf { info -> info.places.any { it.draft == s.draft } }?.let { b to it } }
        val base = kept?.first ?: s.draft.copy(occurrence = null)
        val info = kept?.second ?: placesFor(base, goal)
        val places = info?.places.orEmpty()
        val picked = if (s.draft == base) null else places.indexOfFirst { it.draft == s.draft }.takeIf { it >= 0 }
        unpicked = if (s.draft == base) null else base
        placeList = places
        val highlights = when {
            picked != null -> places[picked].rewrites
            // 입력창에 친 nth_rw 의 번호가 맞는 자리 수보다 크다.
            s.draft != base -> emptyList()
            else -> info?.rewrites.orEmpty()
        }
        val pickable = places.isNotEmpty()
        val byArgs = info?.byArgs == true
        // 방향 안내는 조립대가 바뀔 때마다 다시 정한다(← 를 켜면 사라진다). 다른 메시지는 그대로 둔다.
        val own = s.message?.takeIf { it != tipShown && it != pickShown }
        val tip = if (own == null && info == null) directionTip(base, goal) else null
        tipShown = tip
        val hyp = (base.at as? Location.Hyp)?.name
        val message = if (pickable && picked == null && own == null) {
            ProofMessage(
                when {
                    info?.blank == true -> Messages.pickNumber(hyp)
                    info?.free == true -> Messages.pickValue(hyp)
                    hyp == null -> if (byArgs) Messages.pickExpression(places.size) else Messages.pickPlace(places.size)
                    byArgs -> Messages.pickExpressionInHyp(places.size, hyp)
                    else -> Messages.pickPlaceInHyp(places.size, hyp)
                },
            )
        } else {
            own ?: tip
        }
        pickShown = message.takeIf { it != own && it != tip }
        return s.copy(
            highlight = highlights.firstOrNull(), highlights = highlights,
            placesPickable = pickable, places = places.map { it.path }, placesByArgs = byArgs && pickable,
            pickedPlace = picked, message = message, placesAt = if (info != null) base.at else Location.Goal,
        )
    }

    /** 지금 메시지 줄에 띄운 "자리를 고르세요" 안내. 대상을 목표에서 가정으로 바꾸면 다시 정한다. */
    private var pickShown: ProofMessage? = null

    /** 지금 메시지 줄에 띄운 방향 안내. 조립대가 바뀌면 지우고 다시 정한다. */
    private var tipShown: ProofMessage? = null

    /**
     * 조립대의 `rw` 카드가 지금 방향으로는 목표에 맞지 않는데 반대 방향으로는 맞으면, 방향 토글(←)을 알려 주는 한 줄.
     * 입문 4 처럼 ← 가 처음 필요한 곳에서 별을 쓰는 힌트 없이도 왜 ← 가 필요한지 보이게 한다.
     */
    private fun directionTip(draft: TacticDraft, goal: Goal?): ProofMessage? {
        if (goal == null || draft.tactic != TacticDraft.RW || draft.at != Location.Goal) return null
        val rule = draft.rules.singleOrNull() ?: return null
        if (placesFor(draft, goal) != null) return null
        val flipped = draft.copy(rules = listOf(rule.copy(reverse = !rule.reverse)), occurrence = null)
        if (placesFor(flipped, goal) == null) return null
        val card = (Hand.hypsOf(goal) + cards).firstOrNull { it.name == rule.term.name } ?: return null
        val eq = (if (card.kind == HandCardKind.HYP) Equation.ofHyp(card.statement) else Equation.ofCard(card.statement))
            ?: return null
        val lhs = eq.lhs.shape(eq.patternVars)
        val rhs = eq.rhs.shape(eq.patternVars)
        return ProofMessage(if (rule.reverse) Messages.tryForward(missing = rhs, present = lhs) else Messages.tryReverse(missing = lhs, present = rhs))
    }

    /** 처음 받는 카드 가운데 아직 설명을 보지 않은 것. 규칙 카드와 택틱 카드만 설명한다. */
    private fun introFor(): List<Card> {
        val ids = stage.given.cards + stage.given.tactics
        val cards = ids.filter { it !in introduced }.mapNotNull { id -> worlds.cards.firstOrNull { it.id == id } }
            .filter { (it.kind == CardKind.SEED || it.kind == CardKind.TACTIC) && it.about.isNotBlank() }
        // 모범 풀이에 ← 가 처음 나오는 판(입문 4)에서는 방향 토글 설명도 한 번 띄운다. 새 카드는 아니지만 꼭 알아야 하는 단추다.
        val reverse = stage.solution.any { '←' in it } && Tips.REVERSE_ID !in introduced
        // ∃ 가 처음 보이는 판(군 12)에서는 그 기호를 읽는 법을 들어올 때마다 띄운다.
        val exists = Tips.explainsExists(worlds, stage, introduced)
        // 낯선 개념(군, 닮은 꼴, 켤레 같은 말)이 나오는 판에서는 그 설명을 규칙 카드보다 먼저 띄운다.
        // 이름난 정리를 증명하는 판(☠)에서는 어렵고 길다는 것과 온실을 쓰라는 권고를 맨 앞에 띄운다.
        return listOfNotNull(Tips.grand(stage, board, introduced)) + Tips.concepts(worlds, stage, introduced) + cards +
            listOfNotNull(Tips.reverse.takeIf { reverse }, Tips.exists.takeIf { exists })
    }

    /** 설명을 이미 본 카드. [open] 에서 저장소에서 읽는다. */
    private var introduced: Set<String> = emptySet()

    /** 새 증명 상태를 화면 값으로 옮긴다. */
    private fun show(proof: ProofState, base: ProofUiState) {
        val goal = proof.goals.firstOrNull()
        val hyps = Hand.hypsOf(goal)
        val clear = when {
            !proof.done -> null
            // 내 정리: 등록까지 됐을 때만 끝난 것이다. 별도 다음 판도 없고, 카드 한 장이 생긴다.
            proof.solved && custom != null -> customCard?.let { card ->
                ClearResult(stars = 0, moves = base.moves, par = 0, hintUsed = base.hintUsed, rewards = emptyList(), next = null, custom = card)
            }
            proof.solved -> base.moves.let { moves ->
                val rewards = stage.reward.cards.mapNotNull { id -> worlds.cards.firstOrNull { it.id == id } }
                val next = nextStage()
                // 표 월드(자연수+)는 어느 판의 보상에도 적혀 있지 않다. 여는 판들 가운데 마지막 것을 깬 때에 열렸다고 알린다.
                val boards = worlds.worlds.filter { w -> w.board && stage.id in w.requires && w.requires.all { it == stage.id || it in clearedEarlier } }.map { it.name }
                val opened = if (clearedBefore) emptyList() else stage.reward.worlds.mapNotNull { w -> worlds.worlds.firstOrNull { it.id == w }?.name } + boards
                ClearResult(
                    stars = ProofUiState.stars(base.hintUsed && !hintFree),
                    moves = moves, par = stage.par, hintUsed = base.hintUsed,
                    rewards = rewards,
                    newCards = if (clearedBefore) emptyList() else rewards,
                    next = next,
                    worldDone = !clearedBefore && lastMain,
                    opensWorld = opened.isNotEmpty(),
                    worldName = world?.name ?: stage.world,
                    openedWorlds = opened,
                    nextWorld = next?.takeIf { it.world != stage.world }?.let { n -> worlds.worlds.firstOrNull { it.id == n.world }?.name ?: n.world },
                    opensChallenge = !clearedBefore && gate && worldStages.any { it.kind == StageKind.CHALLENGE },
                    tidyGained = !clearedBefore && stage.reward.tidySlots > 0,
                    board = board,
                    restricted = if (!restricted) null
                    else if (Restricted.metPar(stage.par, moves, base.hintUsed)) RestrictedMark.PAR else RestrictedMark.CLEARED,
                )
            }
            else -> null
        }
        _state.value = withPlaces(base.copy(
            goals = proof.goals,
            // `use` 는 엔진이 첫 목표에 witness 를 붙였을 때만 밝다.
            tactics = base.tactics.map { if (it.name == TacticDraft.USE) it.copy(dim = goal?.witness == null) else it },
            preview = null,
            haveAnswer = null,
            setMore = false,
            variables = Hand.variablesOf(goal),
            // "또는" 가정은 그 수를 배운 판에서만 선택지에 나온다.
            // "그리고" 가정과 ↔ 가정도 같다. 화면의 차례대로 섞어 보여 준다.
            caseHyps = Hand.caseHypsOf(goal, or = TacticDraft.CASES_OR in allowed, and = TacticDraft.CASES_AND in allowed),
            // 대상 토글은 그 수를 배운 판에서만 나온다. 못 쓰는 대상을 보여 주고 서버가 막게 하지 않는다.
            targets = if (TacticDraft.AT in allowed) hyps.map { it.name } else emptyList(),
            applyTargets = if (TacticDraft.APPLY in allowed) hyps.map { it.name } else emptyList(),
            tabs = Hand.tabs(worlds, cards, hyps, base.pinned, world = tabWorld),
            handSize = hyps.size + cards.size,
            drawer = drawerView(goal, base.pinned, base.log),
            bar = barFor(base.input, goal),
            canUndo = history.isNotEmpty(),
            clear = clear,
            message = when {
                proof.done && !proof.solved -> ProofMessage(Messages.NOT_ACCEPTED, bad = true, detail = proof.proofError)
                proof.solved && custom != null && clear == null ->
                    ProofMessage(Messages.customNotRegistered(customProblem), bad = true, detail = customProblem?.message)
                else -> base.message
            },
        ))
    }

    /** 목표에서 탭할 수 있는 자리 하나. 고르면 조립대가 [draft] 가 되고 [rewrites] 가 바뀐다. */
    private data class Place(val path: ExprPath, val draft: TacticDraft, val rewrites: List<ExprPath>)

    /** [rewrites]: 고르지 않고 적용하면 바뀔 자리. [places]: 고를 수 있는 자리(고를 수 없으면 빈 목록). */
    private class PlaceInfo(
        val rewrites: List<ExprPath>,
        val places: List<Place>,
        val byArgs: Boolean,
        /** 카드가 찾는 모양이 빈칸 하나뿐이라, 고르지 않고는 적용할 수 없는지. */
        val blank: Boolean = false,
        /** 맞는 곳은 있지만 바꿔 넣을 식에 빈칸이 남아, 그 빈칸에 넣을 수를 골라야 하는지. 자리는 "바꿀 곳"이 아니라 "쓸 수"다. */
        val free: Boolean = false,
    )

    /** 식 안의 수(변수, 숫자, 수끼리의 연산)의 자리 전부, 왼쪽에서 오른쪽으로. `=`, `≠`, `→` 같은 명제의 뼈대는 수가 아니다. */
    private fun numberPaths(root: Expr): List<List<Int>> {
        val out = ArrayList<List<Int>>()
        fun visit(e: Expr, path: List<Int>) {
            val number = !(e is Expr.App && e.op in PROP_OPS) && !(e is Expr.Var && e.name in PROP_NAMES)
            if (number) out.add(path)
            if (e is Expr.App) e.args.forEachIndexed { i, arg -> visit(arg, path + i) }
        }
        visit(root, emptyList())
        return out
    }

    private fun Expr.at(path: List<Int>): Expr = path.fold(this) { e, i -> (e as Expr.App).args[i] }

    /**
     * 조립대에 카드 한 장이 목표나 가정 하나를 향해 있을 때(`rw [c]`, `rw [c] at h`), 그 카드가 바꿀 자리와 고를 수 있는 자리.
     * 자리는 향한 식(목표, 또는 그 가정)의 트리 안의 길이다.
     * 고르지 않으면 처음 맞는 곳에서 빈칸이 정해지고 그와 같은 식이 모두 바뀐다(Lean 의 rw 와 같다).
     *
     * `nth_rw` 를 배웠으면 고를 수 있다. 카드가 서로 다른 식 여러 곳에 맞으면(`a + (b + c)` 의 `add_comm`)
     * 맞는 곳마다 그 식에 맞춘 인자를 채운 줄이 되고, 같은 식이 여러 곳이면 그 가운데 한 곳만 바꾸는 `nth_rw` 가 된다.
     * Lean 은 빈칸이 남은 `nth_rw` 를 Kotlin 과 다르게 셀 수 있으므로, 서로 다른 식을 고를 때는 언제나 인자를 채운다.
     */
    private fun placesFor(draft: TacticDraft, goal: Goal?): PlaceInfo? {
        if (goal == null || draft.tactic != TacticDraft.RW) return null
        // 바꿔 쓸 식: 목표, 또는 `at h` 로 고른 가정.
        val subject = when (val at = draft.at) {
            Location.Goal -> Board.expr(goal.target, goal.tree)
            is Location.Hyp -> goal.hyps.firstOrNull { it.name == at.name }?.let { Board.expr(it.type, it.tree) }
        }
        val rule = draft.rules.singleOrNull() ?: return null
        val card = (Hand.hypsOf(goal) + cards).firstOrNull { it.name == rule.term.name } ?: return null
        val base = (if (card.kind == HandCardKind.HYP) Equation.ofHyp(card.statement) else Equation.ofCard(card.statement))
            ?: return null
        val given = (rule.term as? TermRef.Card)?.args.orEmpty()
        val applied = base.applyArgs(given.map { Expr.parse(it) ?: return null }) ?: return null
        val eq = if (rule.reverse) applied.reversed() else applied
        // 우리가 쓴 모양이 Lean 이 준 문자열과 다르면 자리를 믿을 수 없으니 칠하지 않는다([Board.expr]).
        val target = subject ?: return null
        val blank = eq.lhs
        if (blank is Expr.Var && blank.name in eq.patternVars) {
            // 거꾸로 쓴 add_zero 처럼 찾을 모양이 빈칸 하나뿐인 카드. 어떤 수에든 맞아서 Lean 은 어디를 바꿀지 정하지 못한다.
            // 식 안의 수 하나하나가 고를 자리가 되고, 고르면 그 수가 카드의 인자로 들어간다(`rw [← add_zero a]`).
            if (NTH_RW !in allowed) return null
            val places = numberPaths(target).mapNotNull { path ->
                val instance = target.at(path)
                val args = argsFor(eq, mapOf(blank.name to instance)) ?: return@mapNotNull null
                val copies = target.occurrences(instance)
                val occurrence = if (copies.size > 1) copies.indexOf(path) + 1 else null
                // 같은 수 안에 든 같은 수(`a + a` 안의 `a` 를 고른 뒤의 바깥 식)는 번호를 셀 수 없으니 뺀다.
                if (occurrence == 0) return@mapNotNull null
                val term = TermRef.Card(rule.term.name, given + args)
                Place(path, draft.copy(rules = listOf(rule.copy(term = term)), occurrence = occurrence), listOf(path))
            }
            return PlaceInfo(emptyList(), places, byArgs = true, blank = true)
        }
        val first = target.findFirst(eq.lhs, eq.patternVars) ?: return null
        val firstInstance = eq.lhs.instantiate(first.binding)
        val rewrites = target.occurrences(firstInstance)
        if (NTH_RW !in allowed) return PlaceInfo(rewrites, emptyList(), byArgs = false)

        val free = eq.freeVars
        if (free.isNotEmpty()) {
            // 거꾸로 쓴 mul_zero(`0` → `□ * 0`)처럼, 맞는 곳을 찾아도 바꿔 넣을 식의 빈칸이 남는 카드.
            // 그대로 보내면 Lean 은 그 빈칸을 `?m.4` 로 남기고 서버는 받지 않는다(`value_needed`).
            // 식 안의 수 하나하나가 고를 자리가 되고, 고르면 그 수가 카드의 인자로 들어간다(`rw [← mul_zero a]`).
            val name = free.singleOrNull()
            if (name == null) return PlaceInfo(rewrites, emptyList(), byArgs = false)
            val places = numberPaths(target).distinctBy { target.at(it) }.mapNotNull { path ->
                val binding = first.binding + (name to target.at(path))
                val args = eq.patternVars.takeWhile { it in binding }.map { binding.getValue(it).print() }
                if (name !in eq.patternVars.take(args.size)) return@mapNotNull null
                val term = TermRef.Card(rule.term.name, given + args)
                Place(path, draft.copy(rules = listOf(rule.copy(term = term)), occurrence = null), rewrites)
            }
            return PlaceInfo(rewrites, places, byArgs = true, free = true)
        }

        val matches = if (eq.patternVars.isEmpty()) emptyList() else target.findAll(eq.lhs, eq.patternVars)
        if (matches.map { eq.lhs.instantiate(it.binding) }.distinct().size > 1) {
            val places = matches.mapNotNull { match ->
                val args = argsFor(eq, match.binding) ?: return@mapNotNull null
                val instance = eq.lhs.instantiate(match.binding)
                val copies = target.occurrences(instance)
                val occurrence = if (copies.size > 1) copies.indexOf(match.path) + 1 else null
                val term = TermRef.Card(rule.term.name, given + args)
                val picked = draft.copy(rules = listOf(rule.copy(term = term)), occurrence = occurrence)
                Place(match.path, picked, if (occurrence != null) listOf(match.path) else copies)
            }
            return PlaceInfo(rewrites, places, byArgs = true)
        }
        val places = if (rewrites.size > 1) {
            rewrites.mapIndexed { i, at -> Place(at, draft.copy(occurrence = i + 1), listOf(at)) }
        } else {
            emptyList()
        }
        return PlaceInfo(rewrites, places, byArgs = false)
    }

    /**
     * 맞은 곳의 [binding] 으로 카드에 줄 인자(남은 자리를 앞에서부터). 바꿀 식에 나오는 자리를 다 채우지 못하면 null.
     * `add_comm` 이 `b + c` 에 맞으면 `[b, c]`, 식이 한 덩어리가 아니면 [render] 가 괄호로 감싼다.
     */
    private fun argsFor(eq: Equation, binding: Map<String, Expr>): List<String>? {
        val args = eq.patternVars.takeWhile { it in binding }.map { binding.getValue(it).print() }
        val needed = eq.lhs.variables().filter { it in eq.patternVars }.toSet()
        return args.takeIf { eq.patternVars.take(args.size).containsAll(needed) }
    }

    private fun barFor(input: String, goal: Goal?): List<BarKey> =
        CommandBar.keys(input, Hand.hypsOf(goal).map { it.name } + cards.map { it.name })

    /** 수가 아닌 가정(식)의 이름. */
    private fun propHyps(goal: Goal?): List<String> = goal?.hyps.orEmpty().filter { !isDeclaredType(it.type, Hand.lettersOf(goal)) }.map { it.name }

    private fun hypNames(goal: Goal?): Set<String> = goal?.hyps.orEmpty().map { it.name }.toSet()

    private suspend fun release() {
        if (issued.isEmpty()) return
        val ids = issued.toList()
        issued.clear()
        proof = null
        try {
            engine.release(ids)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 엔진이 죽었다면 버릴 상태도 없다.
        }
    }

    /** 엔진과 말이 통하지 않으면 화면에 알리고 null 을 돌려준다. */
    private suspend fun <T> guarded(block: suspend () -> T): T? = try {
        block()
    } catch (e: EngineException) {
        _state.value = _state.value.copy(message = ProofMessage(Messages.ENGINE_DOWN, bad = true, detail = e.message))
        null
    }

    private companion object {
        /** 자리 고르기를 여는 택틱 카드. 택틱 줄의 버튼은 아니고, 목표의 자리를 탭하는 것으로 쓴다. */
        const val NTH_RW = "nth_rw"

        /** 택틱 단추에 하는 일을 함께 적는 월드. */
        const val INTRO_WORLD = "intro"

        /** 택틱 단추의 글자. 입문 월드에서는 하는 일을 앞에 붙인다("같으면 끝내기 · rfl"). */
        private fun actionLabel(stage: Stage, tactic: String): String {
            val key = "tactic.action.$tactic"
            return if (stage.world == INTRO_WORLD && GameText.has(key)) GameText[key] else tactic
        }

        /** 택틱 줄에 놓이는 순서. 5단계에서는 등식 월드의 세 장만 둔다. */
        val TACTIC_ROW = listOf(TacticDraft.RFL, TacticDraft.RW, TacticDraft.INDUCTION)

        /** 함의 숲과 소거에서 배우는 단추. 배운 판부터 택틱 줄에 붙는다. */
        val FOREST_ROW = listOf(TacticDraft.EXACT, TacticDraft.INTRO, TacticDraft.APPLY, TacticDraft.CONTRADICTION, TacticDraft.CASES,
            TacticDraft.OBTAIN, TacticDraft.LEFT, TacticDraft.RIGHT, TacticDraft.CONSTRUCTOR, TacticDraft.HAVE, TacticDraft.SET)

        /** 수가 아니라 명제를 만드는 기호와 이름. 빈칸 카드의 자리를 고를 때 뺀다. */
        val PROP_OPS = setOf("=", "≠", "→", "≤", "<", "≥", ">", "∣", "∧", "∨", "↔", "¬", "∈", "⊆")
        val PROP_NAMES = setOf("False", "True")
    }
}
