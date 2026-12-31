package org.comseung.mylean.core.game

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.engine.api.ProofEngine
import org.comseung.mylean.engine.fake.ScriptedEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 증명 화면의 상태 기계를 실제 Lean 서버의 응답(4단계가 녹화한 protocol/recordings/stages)으로 돌린다.
 * 손으로 쓴 가짜 엔진이 아니라 진짜 서버가 낸 줄로도 모든 판이 끝나는지 확인한다.
 */
class RecordedStagesTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private suspend fun engine(): ProofEngine =
        ScriptedEngine.forStages(worlds.stages.map { it.id }).also { it.start(worlds.contentVersion) }

    @Test
    fun everyStageHasARecording() {
        assertEquals(worlds.stages.size, ScriptedEngine.loadStageRecordings(worlds.stages.map { it.id }).size)
    }

    /** 모든 판을 모범 풀이를 입력줄로 넣어 별 셋에 끝난다 */
    @Test
    fun finishesEveryStageOnRecordedLeanResponses() = runTest {
        val engine = engine()
        for (stage in worlds.stages) {
            val session = ProofSession(engine, worlds, stage)
            session.open()
            assertEquals(stage.id, stage.goal.target, session.state.value.goals.single().target)
            for (line in stage.solution) {
                session.submit(line)
                assertNull("${stage.id} $line: ${session.state.value.message}", session.state.value.message)
            }
            val clear = session.state.value.clear
            assertNotNull("${stage.id} 가 끝나지 않음", clear)
            assertEquals(stage.id, 1, clear!!.stars)
            session.close()
        }
    }

    /**
     * 입문·씨앗·덧셈·곱셈·거듭제곱 마흔여덟 판과 함의 숲 열한 판은 진짜 서버의 응답으로도 카드만 눌러 끝난다(7단계의 끝난 기준).
     * 함의 숲의 수는 택틱 단추(exact, intro, apply)와 손패의 가정·카드, 대상 토글로 만든다.
     * 소거 아홉 판도 같다. `contradiction` 과 `cases` 는 단추로, 가정 안의 자리(`rw [add_comm b 2] at h`)는 자리 단추로 만든다.
     * 입문과 씨앗에서는 다음에 쓸 카드가 기본 탭(이 월드)에 있다. 덧셈 월드의 귀납법은 변수 고르기로,
     * `nth_rw 2 [...]` 와 `rw [add_comm b c]` 는 목표의 자리를 탭해서 만든다.
     */
    @Test
    fun everyStageFinishesWithCardsFromTheDefaultTab() = runTest {
        val engine = engine()
        // 모든 월드의 모든 판. 카드로 조립할 수 없는 조작을 쓰는 월드가 생기면 여기서 이름을 적어 뺀다.
        val stages = worlds.stages
        for (stage in stages) {
            val session = ProofSession(engine, worlds, stage)
            session.open()
            // 표 월드(자연수+)의 판에는 "이 월드" 탭이 없다. 처음 펴는 탭은 "전체"다.
            val tab = if (worlds.worlds.first { it.id == stage.world }.board) Hand.ALL else Hand.HERE
            assertEquals(stage.id, tab, session.state.value.currentTab?.id)
            for (line in stage.solution) {
                session.assembleWithCards(stage.id, line, tab, strict = stage.world !in setOf("add", "mul", "pow", "expand"))
                assertEquals(stage.id, line, session.state.value.input)
                session.apply()
                assertEquals("${stage.id} $line", stage.id, session.state.value.stage.id)
            }
            assertEquals(stage.id, 1, session.state.value.clear?.stars)
            assertEquals(stage.id, stage.solution, session.state.value.log)
            session.close()
        }
    }

    /**
     * [line] 을 카드로만 조립한다: 택틱 카드, 손패 카드, 방향 토글, 변수 고르기, 목표의 자리 탭.
     * [strict] 이면 카드가 [tab] 에 있어야 하고, 아니면 없을 때 전체 탭에서 꺼낸다(플레이어도 그렇게 한다).
     */
    private suspend fun ProofSession.assembleWithCards(stageId: String, line: String, tab: String, strict: Boolean) {
        val now = state.value
        // 손패에서 이름으로 카드를 꺼낸다. [strict] 이면 [tab] 에 있어야 한다.
        fun pick(name: String): HandCard {
            val card = now.tabs.first { it.id == tab }.cards.firstOrNull { it.name == name }
            if (strict) assertNotNull("$stageId: $name 이 $tab 탭에 없음", card)
            return card ?: now.tabs.first { it.id == Hand.ALL }.cards.first { it.name == name }
        }
        fun button(name: String) = selectTactic(name)
        when (val command = TacticParser.parse(line, now.goals.first().hyps.map { it.name }.toSet())) {
            is TacticCommand.Exact -> {
                button("exact")
                putCard(pick(command.term.name))
            }
            is TacticCommand.Intro -> button("intro")
            is TacticCommand.Apply -> {
                button("apply")
                putCard(pick(command.term.name))
                (command.at as? Location.Hyp)?.let { at ->
                    assertTrue("$stageId: apply 를 ${at.name} 에 댈 수 없음 ${now.applyTargets}", at.name in now.applyTargets)
                    setTarget(at)
                }
            }
            is TacticCommand.Rw if command.at is Location.Hyp -> {
                val at = command.at as Location.Hyp
                val rule = command.rules.single()
                selectTactic("rw")
                putCard(pick(rule.term.name))
                if (rule.reverse) setReverse(true)
                assertTrue("$stageId: rw 를 ${at.name} 에 댈 수 없음 ${now.targets}", at.name in now.targets)
                setTarget(at)
                if (state.value.input != line) {
                    // 소거 4~7: 가정 안의 자리도 고른다. 자리는 그 가정의 식 안의 것이다.
                    assertTrue("$stageId: $line 을 만들 자리가 없음 (${state.value.input})", state.value.placesPickable)
                    assertEquals(stageId, at, state.value.placesAt)
                    val found = state.value.places.indices.any { i ->
                        pickPlace(i)
                        (state.value.input == line).also { if (!it) pickPlace(i) }
                    }
                    assertTrue("$stageId: 어느 자리를 골라도 $line 이 되지 않음", found)
                }
            }
            TacticCommand.Contradiction -> button("contradiction")
            is TacticCommand.Cases -> {
                selectTactic("cases")
                // 순서 6부터는 "또는" 가정도 선택지에 있다.
                assertTrue("$stageId: ${command.variable} 를 고를 수 없음 ${state.value.caseChoices}", command.variable in state.value.caseChoices)
                setVariable(command.variable)
            }
            // have: 카드를 올리면 칸이 생긴다. 가정은 손패에서 눌러 넣고, 수는 칩으로 넣는다. 새 가정의 이름은 조립대가 붙인다.
            is TacticCommand.Have -> {
                val all = now.tabs.first { it.id == Hand.ALL }.cards
                selectTactic("have")
                putCard(all.first { it.name == command.head })
                assertNotNull("$stageId: have 의 칩이 없음", state.value.chips)
                var num = 0
                for (arg in command.args) {
                    val hyp = all.firstOrNull { it.kind == HandCardKind.HYP && it.name == arg }
                    if (hyp != null) {
                        putCard(hyp)
                        continue
                    }
                    // `(succ n)`, `(a - k)` 처럼 만든 수는 use 와 같이 칩을 차례로 누른다: succ, n 그리고 a, -, k.
                    val chips = state.value.chips!!
                    // 실수 나무의 `-a` 는 부호도 되는 `-` 칩을 빈칸에서 누르고 a 를 누른다.
                    val signed = chips.ops.any { it.isSign }
                    val tokens = arg.replace("(", " ").replace(")", " ").replace("⁻¹", " ⁻¹").replace("ᶜ", " ᶜ")
                        .let { if (signed) it.replace("-", " - ") else it }.split(' ').filter { it.isNotEmpty() }
                    // 둘째 칸부터 앞에 붙는 칩(`f`)으로 시작하면 그 칸을 먼저 누른다. 누르지 않으면 앞 칸의 값을 감싼다(`f (f x)`).
                    if (num > 0 && chips.ops.any { it.text == tokens.first() }) focusHaveNum(num)
                    num++
                    for (token in tokens) {
                        val op = chips.ops.firstOrNull { it.text == token }
                        if (op != null) {
                            useOp(op)
                        } else {
                            assertTrue("$stageId: have 의 칩에 $token 이 없음 ${chips.vars} ${chips.nums}", token in chips.vars || token in chips.nums)
                            useAtom(token)
                        }
                    }
                }
                // 칸이 다 차면 생길 가정이 미리 보인다. 모범 풀이의 줄이니 까닭 글이 아니라 식이다.
                assertNull("$stageId $line: ${state.value.havePreview?.problem}", state.value.havePreview?.problem)
                assertEquals("$stageId $line", command.name, state.value.havePreview?.name)
            }
            TacticCommand.Rfl -> selectTactic("rfl")
            is TacticCommand.Induction -> {
                selectTactic("induction")
                assertTrue("$stageId: 변수 ${command.variable} 를 고를 수 없음 ${now.variables}", command.variable in state.value.variables)
                setVariable(command.variable)
            }
            is TacticCommand.Rw -> {
                val rule = command.rules.single()
                val name = rule.term.name
                val card = now.tabs.first { it.id == tab }.cards.firstOrNull { it.name == name }
                // 추천은 카드를 앞 방향으로만 맞춰 본다. 거꾸로 쓰는 카드(입문 4)는 전체 탭에서 찾는다.
                if (strict) assertNotNull("$stageId: $name 이 $tab 탭에 없음", card)
                val pick = card ?: now.tabs.first { it.id == Hand.ALL }.cards.first { it.name == name }
                selectTactic("rw")
                putCard(pick)
                if (rule.reverse) setReverse(true)
                if (state.value.input != line) {
                    // 인자가 붙은 줄과 nth_rw 는 목표에서 자리를 탭해 만든다. 틀린 자리는 다시 눌러 푼다.
                    assertTrue("$stageId: $line 을 만들 자리가 없음 (${state.value.input})", state.value.placesPickable)
                    val tried = ArrayList<String>()
                    val found = state.value.places.indices.any { i ->
                        pickPlace(i)
                        tried += state.value.input
                        (state.value.input == line).also { if (!it) pickPlace(i) }
                    }
                    assertTrue("$stageId: 어느 자리를 골라도 $line 이 되지 않음 $tried", found)
                }
            }
            // 부등식의 수. 값은 칩을 계산기처럼 눌러 만든다: `succ c` 는 succ, c 이고 `d + e` 는 d, +, e 다.
            // 괄호는 누르는 칩이 아니다. `(2 ^ k) + c` 는 2, ^, k, +, c 이고, `succ (a + b)` 는 a, +, b 를 만든 뒤 succ 로 감싼다.
            is TacticCommand.Use -> {
                button("use")
                val witness = state.value.witness
                assertNotNull("$stageId: 목표가 수를 묻지 않음", witness)
                // 뒤에 붙는 `⁻¹` 도 칩 하나다: `a⁻¹ * b` 는 a, ⁻¹, *, b.
                val tokens = command.expr.replace("⁻¹", " ⁻¹").split(' ').map { it.trim('(', ')') }
                val wraps = witness!!.ops.any { it.isPrefix && it.text == tokens.first() } && tokens.size > 2
                for (token in if (wraps) tokens.drop(1) + tokens.first() else tokens) {
                    val op = witness.ops.firstOrNull { it.text == token }
                    if (op != null) {
                        useOp(op)
                    } else {
                        assertTrue("$stageId: 재료 칩에 $token 이 없음 ${witness.vars} ${witness.nums}", token in witness.vars || token in witness.nums)
                        useAtom(token)
                    }
                }
            }
            is TacticCommand.Obtain -> {
                button("obtain")
                // 가정이 하나뿐이면 슬롯에 미리 들어가 있다.
                if (state.value.input != line) putCard(pick(command.from))
            }
            TacticCommand.Left -> button("left")
            TacticCommand.Constructor -> button("constructor")
            TacticCommand.Right -> button("right")
            // 치환: 단추를 누르면 칠판 위에 버블이 뜨고, 그중 하나를 고른다. 큰 덩어리가 아니면 "더 보기" 뒤에 있다.
            // have 와 같이 힌트 1단계는 이 줄을 찾아 주지 않으므로 단추가 빛나는지는 보지 않는다.
            is TacticCommand.Set -> {
                selectTactic("set")
                if (state.value.input != line) {
                    val index = state.value.setAll.indexOfFirst { it.str == command.expr }
                    assertTrue("$stageId: ${command.expr} 버블이 없음 ${state.value.setAll.map { it.str }}", index >= 0)
                    if (state.value.setChoices.none { it.str == command.expr }) toggleSetMore()
                    assertTrue("$stageId: 더 보기를 눌러도 ${command.expr} 이 없음", state.value.setChoices.any { it.str == command.expr })
                    pickSet(index)
                }
            }
            else -> error("$stageId: 카드로 조립할 수 없는 줄: $line")
        }
    }

    /** 녹화된 틀린 수는 서버가 붙인 종류대로 쉬운 문장이 된다 */
    @Test
    fun recordedWrongMovesGetPlainMessages() = runTest {
        val session = ProofSession(engine(), worlds, worlds.stages.first { it.id == "seed.2" })
        session.open()
        session.submit("rw [")
        assertEquals("이 줄을 읽지 못했습니다. 예: rw [add_succ]", session.state.value.message?.text)
        session.submit("decide")
        assertEquals("이 스테이지에서는 decide 택틱을 쓸 수 없습니다.", session.state.value.message?.text)
        session.submit("rw [add_zeroo]")
        assertEquals("그런 이름의 카드나 가정은 없습니다: add_zeroo", session.state.value.message?.text)
        assertTrue(session.state.value.log.isEmpty())
    }
}
