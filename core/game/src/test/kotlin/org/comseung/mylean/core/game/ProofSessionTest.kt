package org.comseung.mylean.core.game

import kotlinx.coroutines.test.runTest
import org.comseung.mylean.core.model.Stage
import org.comseung.mylean.core.model.text.GameText
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.stageNumber
import org.comseung.mylean.core.model.tactic.Location
import org.comseung.mylean.core.model.tactic.TacticCommand
import org.comseung.mylean.core.model.tactic.TacticParser
import org.comseung.mylean.core.model.tactic.TermRef
import org.comseung.mylean.engine.fake.RewritingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.comseung.mylean.engine.api.EngineError
import org.comseung.mylean.engine.api.ErrorKind
import org.comseung.mylean.engine.api.RecoveringProofEngine
import org.comseung.mylean.core.model.expr.write
import org.junit.Test
import java.io.File

/** 가짜 엔진으로 증명 화면의 상태 기계를 끝에서 끝까지 돌린다. 5단계의 끝난 기준이 여기에 있다. */
class ProofSessionTest {

    /** 식 [this] 안에서 길 [path] 가 가리키는 하위 식의 글(지금 표기). */
    private fun String.at(path: List<Int>): String =
        substring(org.comseung.mylean.core.model.expr.Expr.parse(this)!!.write(pretty = false).range(path)!!)


    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )

    private fun stage(id: String): Stage = worlds.stages.first { it.id == id }

    private val seedStages: List<Stage> get() = worlds.worlds.first { it.id == "seed" }.stages.map(::stage)

    private suspend fun open(id: String): ProofSession =
        ProofSession(RewritingEngine.forStage(worlds, stage(id)), worlds, stage(id)).also { it.open() }

    private val ProofSession.now: ProofUiState get() = state.value

    private fun ProofSession.card(name: String): HandCard =
        now.tabs.first { it.id == Hand.ALL }.cards.first { it.name == name }

    /**
     * 한 줄을 카드로만 조립한다: 택틱 카드, 손패 카드, 방향과 대상 토글, 변수 선택.
     * 조립이 끝났을 때 입력창에 찍힌 글자를 돌려준다.
     */
    private suspend fun ProofSession.assemble(line: String): String {
        when (val command = TacticParser.parse(line, now.goals.first().hyps.map { it.name }.toSet())) {
            TacticCommand.Rfl -> selectTactic("rfl")
            is TacticCommand.Induction -> {
                selectTactic("induction")
                setVariable(command.variable)
            }
            is TacticCommand.Rw -> {
                val rule = command.rules.single()
                check(command.occurrence == null && (rule.term as? TermRef.Card)?.args.orEmpty().isEmpty()) {
                    "카드만으로는 조립할 수 없는 줄: $line"
                }
                selectTactic("rw")
                putCard(card(rule.term.name))
                if (rule.reverse) setReverse(true)
                if (command.at != Location.Goal) setTarget(command.at)
            }
            // 함의 숲의 수: 슬롯에는 가정이나 카드 한 장, apply 는 대상 토글까지.
            is TacticCommand.Exact -> {
                selectTactic("exact")
                putCard(card(command.term.name))
            }
            is TacticCommand.Apply -> {
                selectTactic("apply")
                putCard(card(command.term.name))
                if (command.at != Location.Goal) setTarget(command.at)
            }
            is TacticCommand.Intro -> selectTactic("intro")
            // 소거의 수: contradiction 은 단추 하나, cases 는 induction 처럼 수를 고른다.
            TacticCommand.Contradiction -> selectTactic("contradiction")
            is TacticCommand.Cases -> {
                selectTactic("cases")
                setVariable(command.variable)
            }
            // 부등식의 수: obtain 은 가정 하나를 받고, left 와 right 는 단추 하나다.
            is TacticCommand.Obtain -> {
                selectTactic("obtain")
                putCard(card(command.from))
            }
            TacticCommand.Left -> selectTactic("left")
            TacticCommand.Constructor -> selectTactic("constructor")
            TacticCommand.Right -> selectTactic("right")
            // have: 카드를 올리고, 가정은 눌러 넣고, 수는 칩으로 넣는다.
            is TacticCommand.Have -> {
                selectTactic("have")
                putCard(card(command.head))
                for (arg in command.args) {
                    val hyp = now.tabs.first { it.id == Hand.ALL }.cards.firstOrNull { it.kind == HandCardKind.HYP && it.name == arg }
                    if (hyp != null) putCard(hyp) else useAtom(arg)
                }
            }
            // 치환: 단추를 누르고 칠판 위의 버블에서 식을 고른다. 이름은 조립대가 붙인다.
            is TacticCommand.Set -> {
                selectTactic("set")
                if (now.input != line) pickSet(now.setAll.indexOfFirst { it.str == command.expr })
            }
            else -> error("카드로 조립할 수 없는 줄: $line")
        }
        return now.input
    }

    /** 끝난 기준 ①: 씨앗 스테이지 5개를 카드만으로 끝낸다 */
    @Test
    fun finishesAllSeedStagesWithCards() = runTest {
        assertEquals(5, seedStages.size)
        for (stage in seedStages) {
            val session = open(stage.id)
            for (line in stage.solution) {
                session.assemble(line)
                session.apply()
                assertNull("${stage.id} $line: ${session.now.message}", session.now.message)
            }
            val clear = session.now.clear
            assertNotNull("${stage.id} 가 끝나지 않음", clear)
            assertEquals(stage.id, 1, clear!!.stars)
            assertEquals(stage.solution, session.now.log)
        }
    }

    /** 끝난 기준 ②: 씨앗 스테이지 5개를 입력창만으로 끝낸다 */
    @Test
    fun finishesAllSeedStagesWithText() = runTest {
        for (stage in seedStages) {
            val session = open(stage.id)
            for (line in stage.solution) session.submit(line)
            assertEquals(stage.id, 1, session.now.clear?.stars)
            assertEquals(stage.solution, session.now.log)
        }
    }

    /** 끝난 기준 ③: 카드로 조립한 줄과 직접 친 줄은 같은 문자열을 만든다 */
    @Test
    fun cardsAndTextProduceTheSameString() = runTest {
        var compared = 0
        for (stage in worlds.stages.filter(RewritingEngine::canPlay)) {
            val byCards = open(stage.id)
            val byText = open(stage.id)
            for (line in stage.solution) {
                val command = TacticParser.parse(line)
                val needsText = command is TacticCommand.Rw &&
                    (command.occurrence != null || command.rules.any { (it.term as? TermRef.Card)?.args.orEmpty().isNotEmpty() })
                if (needsText) {
                    // 인자 지정과 nth_rw 는 식 트리가 오는 4단계 뒤에 카드로 조립한다. 지금은 양쪽 다 입력창으로 둔다.
                    byCards.submit(line)
                    byText.submit(line)
                    continue
                }
                val assembled = byCards.assemble(line)
                // 조립대가 입력창에 찍은 글자가 곧 모범 풀이의 그 줄이다.
                assertEquals("${stage.id} 조립", line, assembled)
                // 띄어쓰기와 화살표를 다르게 쳐도 같은 조립대가 된다.
                byText.onInputChanged(line.replace("←", "<-").replace("rw [", "rw  [ "))
                // 입력줄에 친 have 는 조립대에 "직접 입력"으로 보인다(use 와 같다). 줄이 같은지만 본다.
                if (command !is TacticCommand.Have) assertEquals("${stage.id} 입력", byCards.now.draft, byText.now.draft)
                byCards.apply()
                byText.apply()
                // Lean 에 간 줄이 글자 하나까지 같다.
                assertEquals(stage.id, byCards.now.log.last(), byText.now.log.last())
                assertEquals(stage.id, line, byText.now.log.last())
                compared++
            }
            assertEquals(stage.id, byCards.now.log, byText.now.log)
            assertEquals(stage.id, stage.solution, byCards.now.log)
            assertEquals(stage.id, byCards.now.clear, byText.now.clear)
        }
        assertTrue("비교한 줄이 너무 적음: $compared", compared >= 40)
    }

    /** 내보낸 스테이지 전부(덧셈 월드와 도전 포함)가 모범 풀이로 별 셋에 끝난다 */
    @Test
    fun everyExportedStageIsSolvableAtPar() = runTest {
        for (stage in worlds.stages.filter(RewritingEngine::canPlay)) {
            val session = open(stage.id)
            for (line in stage.solution) {
                session.submit(line)
                assertNull("${stage.id} $line: ${session.now.message}", session.now.message)
            }
            val clear = session.now.clear ?: error("${stage.id} 가 끝나지 않음")
            assertEquals(stage.id, stage.par, clear.moves)
            assertEquals(stage.id, 1, clear.stars)
            assertEquals(stage.id, stage.reward.cards, clear.rewards.map { it.id })
        }
    }

    /** 틀린 수는 적용되지 않고 이유만 나온다 */
    @Test
    fun wrongMovesLeaveTheGoalAlone() = runTest {
        val session = open("seed.4") // a + 1 = succ a
        val before = session.now.goals

        session.selectTactic("rfl")
        session.apply()
        assertEquals(Messages.RFL_FAILED, session.now.message?.text)

        session.selectTactic("rw")
        session.apply()
        assertEquals(Messages.EMPTY_SLOT, session.now.message?.text)

        session.putCard(session.card("add_zero"))
        session.apply()
        assertEquals("목표에 □ + 0 모양이 없습니다. 다른 카드나 방향을 골라 보세요.", session.now.message?.text)
        assertTrue(session.now.message!!.bad)
        assertTrue(session.now.message!!.detail!!.contains("Did not find an occurrence"))

        session.setReverse(true)
        session.apply()
        assertEquals("이 방향으로는 카드를 어디에 쓸지 정할 수 없습니다. 방향을 바꿔 보세요.", session.now.message?.text)

        session.submit("rw [add_comm]")
        assertEquals("아직 없는 카드입니다: add_comm", session.now.message?.text)
        session.submit("rw [add_zeroo]")
        assertEquals("그런 이름의 카드나 가정은 없습니다: add_zeroo", session.now.message?.text)
        session.submit("induction a")
        // 아직 안 나온 택틱을 직접 치면 어느 월드 몇 번 판에서 열리는지 알린다.
        assertEquals("induction 택틱은 아직 열리지 않았습니다. 월드 \"덧셈\" 1번 판에서 열리고, 그다음부터 쓸 수 있습니다.", session.now.message?.text)
        session.submit("rw [")
        assertEquals("이 줄을 읽지 못했습니다. 예: rw [add_succ]", session.now.message?.text)

        assertEquals(before, session.now.goals)
        assertEquals(emptyList<String>(), session.now.log)
        assertFalse(session.now.canUndo)
        // 틀린 줄은 고쳐 쓸 수 있게 입력창에 남는다.
        assertEquals("rw [", session.now.input)
    }

    /** 모두 지우기는 둔 수를 한 번에 비우고 처음 목표로 돌아간다 */
    @Test
    fun undoAllGoesBackToTheStart() = runTest {
        val session = open("seed.2") // a + 0 + 0 = a
        session.submit("rw [add_zero]")
        session.submit("rw [add_zero]")
        session.undoAll()
        assertEquals("a + 0 + 0 = a", session.now.goals.single().target)
        assertEquals(emptyList<String>(), session.now.log)
        assertFalse(session.now.canUndo)
        assertEquals(Messages.CLEARED_ALL, session.now.message?.text)
        session.undoAll()
        assertEquals(Messages.NOTHING_TO_UNDO, session.now.message?.text)
    }

    /** 월드의 본편을 처음 끝내면 클리어 화면이 정원으로 돌려보내고, 새로 열린 것을 알린다 */
    @Test
    fun finishingAWorldSendsYouBackToTheGarden() = runTest {
        val boss = open("add.9")
        for (line in stage("add.9").solution) boss.submit(line)
        val clear = boss.now.clear!!
        // 덧셈은 보스 뒤에 「정돈」 연습 판이 하나 더 있다. 보스의 클리어 화면은 그 판으로 이어 주고, 새로 열린 것은 여기서 알린다.
        assertFalse(clear.worldDone)
        assertEquals("add.tidy", clear.next?.id)
        assertTrue(clear.opensWorld)
        assertTrue(clear.opensChallenge)
        // 덧셈 보스는 「정돈」을 준다. 클리어 화면이 따로 적어 준다.
        assertTrue(clear.tidyGained)
        // 연습 판이 본편의 마지막이다. 깨면 정원으로 돌아간다. 도전 판과 월드는 보스가 이미 열었다.
        val practice = open("add.tidy")
        for (line in stage("add.tidy").solution) practice.submit(line)
        assertTrue(practice.now.clear!!.worldDone)
        assertFalse(practice.now.clear!!.opensWorld)
        assertFalse(practice.now.clear!!.opensChallenge)
        assertFalse(practice.now.clear!!.tidyGained)
        // 보스가 본편의 마지막인 월드는 그대로다.
        val seedBoss = open("seed.5")
        for (line in stage("seed.5").solution) seedBoss.submit(line)
        assertTrue(seedBoss.now.clear!!.worldDone)
        // 클리어 화면이 끝낸 월드와 새로 열린 월드를 이름으로 적는다.
        assertEquals(worlds.worlds.first { it.id == "seed" }.name, seedBoss.now.clear!!.worldName)
        assertEquals(listOf(worlds.worlds.first { it.id == "add" }.name), seedBoss.now.clear!!.openedWorlds)
        // 처음 끝낸 월드에서는 정원으로 돌아가므로 다음 월드의 판으로 바로 가는 단추가 없다. 다시 풀면 "다음 월드"로 이어 준다.
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        suspend fun seedBossWith() = ProofSession(RewritingEngine.forStage(worlds, stage("seed.5")), worlds, stage("seed.5"), store = store)
            .also { it.open() }.also { for (line in stage("seed.5").solution) it.submit(line) }
        assertTrue(seedBossWith().now.clear!!.worldDone)
        val seedAgain = seedBossWith()
        assertFalse(seedAgain.now.clear!!.worldDone)
        assertEquals(emptyList<String>(), seedAgain.now.clear!!.openedWorlds)
        assertEquals("add.1", seedAgain.now.clear!!.next?.id)
        assertEquals(worlds.worlds.first { it.id == "add" }.name, seedAgain.now.clear!!.nextWorld)

        val middle = open("add.1")
        for (line in stage("add.1").solution) middle.submit(line)
        assertFalse(middle.now.clear!!.worldDone)
        assertEquals(null, middle.now.clear!!.nextWorld)
        assertFalse(middle.now.clear!!.opensWorld)
        assertFalse(middle.now.clear!!.opensChallenge)
        assertFalse(middle.now.clear!!.tidyGained)
    }

    /** 되돌리기는 목표와 기록을 한 수 전으로 돌린다 */
    @Test
    fun undoGoesBackOneMove() = runTest {
        val session = open("seed.2") // a + 0 + 0 = a
        session.undo()
        assertEquals(Messages.NOTHING_TO_UNDO, session.now.message?.text)

        session.submit("rw [add_zero]")
        assertEquals("a + 0 = a", session.now.goals.single().target)
        assertTrue(session.now.canUndo)
        session.submit("rw [add_zero]")
        // rw 는 바꿔 쓰기만 한다. 양변이 같아져도 목표는 남고, 닫는 것은 rfl 이다.
        assertEquals("a = a", session.now.goals.single().target)
        assertNull(session.now.clear)
        session.submit("rfl")
        assertNotNull(session.now.clear)

        session.undo()
        assertNull(session.now.clear)
        assertEquals("a = a", session.now.goals.single().target)
        assertEquals(listOf("rw [add_zero]", "rw [add_zero]"), session.now.log)
        session.undo()
        session.undo()
        assertEquals("a + 0 + 0 = a", session.now.goals.single().target)
        assertFalse(session.now.canUndo)

        for (line in listOf("rw [add_zero]", "rw [add_zero]", "rfl")) session.submit(line)
        assertEquals(1, session.now.clear?.stars)
    }

    /**
     * 힌트는 스테이지의 글 힌트 세 단계다. 한 번이라도 쓰면 이 판의 별을 받지 못하고, 되돌려도 돌아오지 않는다.
     * 맞는 카드를 빛내는 단계와 추천 탭은 없다
     */
    @Test
    fun hintsCostTheStar() = runTest {
        val stage = stage("seed.3")
        val session = open(stage.id)
        assertEquals(3, session.now.hintLevels)
        val tabs = session.now.tabs
        for (level in 1..3) {
            session.hint()
            assertEquals("힌트 $level/3 · ${stage.hints[level - 1]}", session.now.hintText)
            assertTrue(session.now.hintUsed)
        }
        // 힌트는 손패를 바꾸지 않는다. 탭도, 고른 탭도 그대로다.
        assertEquals(tabs, session.now.tabs)
        assertEquals(Hand.HERE, session.now.currentTab!!.id)
        // 끝까지 본 뒤 한 번 더 누르면 첫 단계로 돌아간다.
        session.hint()
        assertEquals(1, session.now.hintLevel)
        assertEquals("힌트 1/3 · ${stage.hints[0]}", session.now.hintText)
        // 띠를 닫으면 글만 사라진다. 다시 누르면 닫은 단계가 다시 열리고, 그다음에 넘어간다.
        session.closeHint()
        assertNull(session.now.hintText)
        assertEquals(1, session.now.hintLevel)
        session.hint()
        assertEquals("힌트 1/3 · ${stage.hints[0]}", session.now.hintText)
        session.hint()
        assertEquals(2, session.now.hintLevel)
        for (line in stage.solution) session.submit(line)
        assertEquals(0, session.now.clear?.stars)
        assertEquals("3수 · 힌트 사용 · 힌트 없이 풀면 별을 받습니다", session.now.clear?.summary)

        session.undo()
        session.submit(stage.solution.last())
        assertEquals(0, session.now.clear?.stars)

        // 다시 하기는 힌트 기록도 지운다.
        session.open()
        assertFalse(session.now.hintUsed)
        for (line in stage.solution) session.submit(line)
        assertEquals(1, session.now.clear?.stars)
    }

    /** 맞지 않는 방향의 가정을 조립대에 올리면 ← 를 켜라는 안내가 뜬다 */
    @Test
    fun aBackwardsHypothesisAsksForTheArrow() = runTest {
        val session = open("intro.5") // h1 : a = b, h2 : e = c, h3 : e = d ⊢ a + c = b + d
        session.submit("rw [h1]")
        assertEquals("b + c = b + d", session.now.goals.single().target)
        // 목표에 e 는 없고 c 만 있다. h2 는 ← 로만 쓸 수 있다.
        session.putCard(session.card("h2"))
        assertEquals(Messages.tryReverse(missing = "e", present = "c"), session.now.message?.text)
    }

    /** `cases` 를 골라 두고 가를 수 있는 가정을 누르면 그 가정이 `cases` 에 들어간다. 택틱이 `apply` 로 바뀌지 않는다 */
    @Test
    fun tappingASplittableHypothesisKeepsCases() = runTest {
        // "그리고" 가정, 그리고 집합의 교집합에 속한다는 가정(정의 한 겹 아래가 "그리고"다).
        for (id in listOf("and.1") + worlds.stages.filter { it.world == "set" }.map { it.id }) {
            val session = open(id)
            session.dismissIntro()
            session.selectTactic("cases")
            val hyp = session.now.caseHyps.firstOrNull() ?: continue
            session.putCard(session.card(hyp))
            assertEquals(id, "cases", session.now.draft.tactic)
            assertEquals(id, hyp, session.now.draft.variable)
        }
        // 가를 수 없는 가정은 예전처럼 그 카드에 맞는 택틱으로 올라간다.
        val session = open("and.1")
        session.dismissIntro()
        session.submit("cases h")
        session.selectTactic("cases")
        session.putCard(session.card("h"))
        assertEquals("apply", session.now.draft.tactic)
    }

    /** 표 월드(자연수+)의 판은 도전 판이어도 힌트를 준다. 처음 누르면 별이 걸려 있다고 알리고, 한 번 더 누르면 첫 힌트가 나온다 */
    @Test
    fun boardStagesGiveHints() = runTest {
        val stage = worlds.stages.first { it.world == "np1" }
        assertEquals(org.comseung.mylean.core.model.StageKind.CHALLENGE, stage.kind)
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        val session = ProofSession(RewritingEngine.forStage(worlds, stage), worlds, stage, store = store).also { it.open() }
        session.dismissIntro()
        assertFalse(session.now.hintsClosed)
        session.hint()
        session.hint()
        assertEquals(1, session.now.hintLevel)
        assertTrue(session.now.hintUsed)
        assertTrue(session.now.hintText.orEmpty().contains(stage.hints[0]))
    }

    /** 표 월드의 판을 깨면 "다음"이 표의 순서로 다음에 오는 못 깬 판이다. 뒤에 없으면 앞에서 찾고, 다 깼으면 표로 돌아갈 뿐이다 */
    @Test
    fun boardStagesLeadToTheNextUnsolvedOne() = runTest {
        val ids = worlds.worlds.first { it.id == "np1" }.stages
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        suspend fun mark(id: String) {
            store.recordClear(org.comseung.mylean.core.model.progress.StageRecord(id, stage(id).par, hintUsed = false, script = stage(id).solution, contentVersion = worlds.contentVersion, clearedAt = 0))
        }
        suspend fun clear(id: String) = ProofSession(RewritingEngine.forStage(worlds, stage(id)), worlds, stage(id), store = store)
            .also { it.open() }.also { for (line in stage(id).solution) it.submit(line) }.now.clear!!
        // 둘째 판은 이미 깼다. 첫 판을 깨면 셋째 판으로 이어 준다.
        mark(ids[1])
        val first = clear(ids[0])
        assertTrue(first.board)
        assertFalse(first.worldDone)
        assertEquals(ids[2], first.next?.id)
        assertNull(first.nextWorld)
        // 뒤의 판을 다 깼으면 앞에 남은 판으로 돌아간다.
        for (id in ids.drop(3)) mark(id)
        assertEquals(ids[2], clear(ids[0]).next?.id)
        // 남은 판이 없으면 다음 판도 없다.
        mark(ids[2])
        assertNull(clear(ids[0]).next)
    }

    /** 이름난 정리 판(표 월드의 난이도 5, ☠)에 들어가면 어렵고 길다는 것과 온실을 쓰라는 안내가 판마다 한 번 뜬다 */
    @Test
    fun grandBoardStagesAdviseTheGreenhouseOnce() = runTest {
        val plain = worlds.stages.first { it.world == "np1" }
        val grandStage = plain.copy(difficulty = org.comseung.mylean.core.game.garden.GRAND_DIFFICULTY)
        val grandWorlds = worlds.copy(stages = worlds.stages.map { if (it.id == plain.id) grandStage else it })
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        suspend fun enter(w: org.comseung.mylean.core.model.Worlds, stage: Stage) =
            ProofSession(RewritingEngine.forStage(w, stage), w, stage, store = store).also { it.open() }
        // 보통 판에는 안내가 없다.
        assertTrue(enter(worlds, plain).now.intro.none(Tips::isGrand))
        val first = enter(grandWorlds, grandStage)
        val tip = first.now.intro.first()
        assertTrue(Tips.isGrand(tip))
        assertEquals(org.comseung.mylean.core.model.text.GameText["tip.grand.about"], tip.about)
        assertTrue(first.now.subtitle.contains(org.comseung.mylean.core.game.garden.GRAND_GLYPH))
        first.dismissIntro()
        // 닫은 뒤에 같은 판에 다시 들어가면 뜨지 않는다.
        assertTrue(enter(grandWorlds, grandStage).now.intro.none(Tips::isGrand))
    }

    /** 도전 판은 힌트를 주지 않는다. 눌러도 까닭만 알리고, 힌트를 쓴 것으로 치지 않아 별은 그대로다 */
    @Test
    fun challengeStagesGiveNoHints() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        val challenges = worlds.stages.filter { it.kind == org.comseung.mylean.core.model.StageKind.CHALLENGE }
        assertTrue(challenges.isNotEmpty())
        val stage = challenges.first { it.id == "pow.c1" }
        val session = ProofSession(RewritingEngine.forStage(worlds, stage), worlds, stage, store = store).also { it.open() }
        session.dismissIntro()
        repeat(3) {
            session.hint()
            assertEquals(Messages.NO_HINT_CHALLENGE, session.now.message?.text)
            assertEquals(0, session.now.hintLevel)
            assertTrue(!session.now.hintUsed)
        }
        // 값 안내("힌트를 보면 별을 못 받는다")도 쓰지 않았고, 풀던 수로 남은 것도 없다.
        assertNull(store.setting(org.comseung.mylean.core.model.progress.SettingKeys.HINT_COST_SEEN))
        assertTrue(store.drafts().isEmpty())
        for (line in stage.solution) session.submit(line)
        assertEquals(1, session.now.clear?.stars)
        assertTrue(!session.now.clear!!.hintUsed)
    }

    /** 입문 월드에서는 힌트를 써도 별을 받고, 첫 힌트의 글이 그것을 알린다 */
    @Test
    fun hintsAreFreeInTheIntroWorld() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        val stage = stage("intro.5")
        val session = ProofSession(RewritingEngine.forStage(worlds, stage), worlds, stage, store = store).also { it.open() }
        session.dismissIntro()
        // 별이 걸려 있지 않으니 첫 누름에 바로 열린다.
        session.hint()
        assertEquals("힌트 1/3 · ${stage.hints[0]}\n${Messages.HINT_FREE}", session.now.hintText)
        session.hint()
        assertEquals("힌트 2/3 · ${stage.hints[1]}", session.now.hintText)
        for (line in stage.solution) session.submit(line)
        assertEquals(1, session.now.clear?.stars)
        assertTrue(org.comseung.mylean.core.model.progress.Progress.compute(worlds, store.records()).starred(stage.id))
        assertNull(store.setting(org.comseung.mylean.core.model.progress.SettingKeys.HINT_COST_SEEN))
    }

    /**
     * 입문 밖에서 힌트를 처음 보려 하면 한 번만 별이 빠진다는 안내만 뜬다.
     * 한 번 더 누르면 열리고, 그 뒤로는 묻지 않는다
     */
    @Test
    fun theFirstPaidHintOnlyTellsItsCost() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        suspend fun session(id: String) = ProofSession(RewritingEngine.forStage(worlds, stage(id)), worlds, stage(id), store = store)

        val first = session("seed.3").also { it.open() }
        first.dismissIntro()
        first.hint()
        assertEquals(Messages.HINT_COST, first.now.message?.text)
        assertEquals(0, first.now.hintLevel)
        assertNull(first.now.hintText)
        assertFalse(first.now.hintUsed)
        assertTrue(store.drafts().isEmpty())
        first.hint()
        assertEquals(1, first.now.hintLevel)
        // 값 안내는 힌트가 열리면 물러난다.
        assertNull(first.now.message)
        assertTrue(first.now.hintUsed)

        // 안내는 한 번뿐이다. 다른 판에서는 힌트가 바로 열린다.
        val later = session("seed.4").also { it.open() }
        later.hint()
        assertEquals(1, later.now.hintLevel)
        assertTrue(later.now.hintUsed)
    }

    /** 힌트를 쓰고 판을 나갔다 다시 열면 별을 잃은 것은 그대로 남고, 힌트는 첫 단계부터 다시 본다 */
    @Test
    fun aReopenedStageRemembersTheHintWasUsed() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        val stage = stage("seed.3")
        suspend fun session() = ProofSession(RewritingEngine.forStage(worlds, stage), worlds, stage, store = store)

        val first = session().also { it.open() }
        first.dismissIntro()
        repeat(3) { first.hint() }
        assertTrue(first.now.hintUsed)
        first.close()

        val again = session().also { it.open(resume = true) }
        assertTrue(again.now.hintUsed)
        assertEquals(0, again.now.hintLevel)
        assertNull(again.now.hintText)
        again.hint()
        assertEquals(1, again.now.hintLevel)
        for (line in stage.solution) again.submit(line)
        assertEquals(0, again.now.clear?.stars)
        again.close()
    }

    /** 본 힌트는 수를 두거나, 틀린 수를 두거나, 물러도 지워지지 않는다. "다시 하기"만 지운다 */
    @Test
    fun aHintStaysThroughMovesAndUndo() = runTest {
        val stage = stage("seed.3")
        val session = open(stage.id)
        repeat(2) { session.hint() }
        val hint = "힌트 2/3 · ${stage.hints[1]}"
        assertEquals(hint, session.now.hintText)

        session.submit(stage.solution.first())
        assertEquals(2, session.now.hintLevel)
        assertEquals(hint, session.now.hintText)

        session.submit("rw [no_such_card]")
        assertTrue(session.now.message!!.bad)
        assertEquals(hint, session.now.hintText)

        session.undo()
        assertEquals(Messages.UNDONE, session.now.message?.text)
        assertEquals(2, session.now.hintLevel)
        assertEquals(hint, session.now.hintText)

        // 이어서 누르면 다음 단계다. 처음으로 돌아가지 않는다.
        session.hint()
        assertEquals("힌트 3/3 · ${stage.hints[2]}", session.now.hintText)

        session.open()
        assertEquals(0, session.now.hintLevel)
        assertNull(session.now.hintText)
    }

    /** 수를 두거나 되돌려도 고른 손패 탭은 그대로다 */
    @Test
    fun theChosenTabSurvivesMovesAndUndo() = runTest {
        val session = open("seed.5") // 1 + 1 = 2
        session.selectTab(Hand.ALL)
        assertEquals("전체", session.now.currentTab!!.label)
        session.submit("rw [add_one]")
        assertNull(session.now.message)
        assertEquals("전체", session.now.currentTab!!.label)
        session.undo()
        assertEquals("전체", session.now.currentTab!!.label)
    }

    /** 입문 월드의 "설명" 단추는 이 판에서 쓰는 택틱의 설명을 다시 연다. 다른 월드에는 없다 */
    @Test
    fun theIntroWorldCanReopenItsExplanations() = runTest {
        val session = open("intro.2")
        assertTrue(session.now.canReview)
        assertEquals(listOf("같으면 끝내기 · rfl", "바꿔 쓰기 · rw", "induction"), session.now.tactics.map { it.label })
        session.dismissIntro()
        assertTrue(session.now.intro.isEmpty())
        session.reviewIntro()
        assertEquals(listOf("rfl", "rw"), session.now.intro.map { it.id })
        assertTrue(session.now.introReview)
        session.dismissIntro()
        assertTrue(session.now.intro.isEmpty())
        assertFalse(session.now.introReview)

        // ← 를 쓰는 판에서는 그 설명도 함께 연다.
        val reverse = open("intro.4")
        reverse.dismissIntro()
        reverse.reviewIntro()
        assertEquals(listOf("rfl", "rw", Tips.REVERSE_ID), reverse.now.intro.map { it.id })

        val seed = open("seed.1")
        assertFalse(seed.now.canReview)
        assertEquals(listOf("rfl", "rw", "induction"), seed.now.tactics.map { it.label })
        seed.dismissIntro()
        seed.reviewIntro()
        assertTrue(seed.now.intro.isEmpty())
    }

    /** 기준 수를 넘겨도 힌트 없이 풀었으면 별을 받는다 */
    @Test
    fun goingOverParKeepsTheStar() = runTest {
        val session = open("seed.5") // 1 + 1 = 2, 기준 3수
        session.submit("rw [one_eq_succ_zero]")
        session.submit("rw [← one_eq_succ_zero]")
        session.submit("rw [add_one]")
        session.submit("rw [two_eq_succ_one]")
        session.submit("rfl")
        assertEquals(5, session.now.clear?.moves)
        assertEquals(1, session.now.clear?.stars)
        assertEquals("5수 · 힌트 없이", session.now.clear?.summary)
        assertEquals(0, ProofUiState.stars(hintUsed = true))
        // rw 에 규칙 둘을 넣으면 두 수로 센다.
        assertEquals(2, ProofUiState.movesOf("rw [add_one, two_eq_succ_one]"))
    }

    /** 손패 탭: 기본은 "이 월드"(가정과 이 월드에서 쓰는 카드), 가정 탭에는 식인 가정만. 추천 탭은 힌트 전에는 없다 */
    @Test
    fun handTabsFollowTheGoal() = runTest {
        val rewrite = open("intro.2") // h : a = b ⊢ a + c = b + c
        assertEquals(listOf("이 월드", "가정", "전체"), rewrite.now.tabs.map { it.label })
        assertEquals(listOf("h"), rewrite.now.tabs.first { it.id == Hand.HYP }.cards.map { it.name })
        assertEquals(listOf("h"), rewrite.now.currentTab!!.cards.map { it.name })
        // 가정을 바꿔 쓰는 `rw … at h` 는 함의 숲 2 에서 배운다. 그 전에는 대상 토글이 없다.
        assertEquals(emptyList<String>(), rewrite.now.targets)
        assertEquals(listOf("a", "b", "c"), rewrite.now.variables)

        val boss = open("seed.5") // 1 + 1 = 2
        assertEquals(listOf("이 월드", "가정", "add", "전체"), boss.now.tabs.map { it.label })
        assertEquals(
            listOf("one_eq_succ_zero", "two_eq_succ_one", "add_zero", "add_succ", "add_one"),
            boss.now.currentTab!!.cards.map { it.name },
        )
        assertEquals("씨앗 4", boss.card("add_one").origin)
        assertEquals(Hand.RULE_ORIGIN, boss.card("add_zero").origin)
        assertEquals(HandCardKind.THEOREM, boss.card("add_one").kind)
        assertEquals(HandCardKind.SEED, boss.card("add_zero").kind)
        boss.selectTab(Hand.ALL)
        assertEquals(5, boss.now.currentTab!!.cards.size)

        val induction = open("add.1")
        induction.submit("induction n")
        assertEquals(2, induction.now.goals.size)
        induction.submit("rw [add_zero]")
        assertEquals(0, induction.now.closedGoals)
        induction.submit("rfl")
        assertEquals(1, induction.now.closedGoals)
        // 덧셈 1 에서는 아직 덧셈 월드에서 얻은 카드가 없어 그 묶음이 없다. "이 월드" 탭에는 가정과,
        // 씨앗 월드에서 받았지만 덧셈 월드의 풀이에 쓰이는 카드(add_zero, add_succ 등)가 있다.
        assertEquals(listOf("이 월드", "가정", "add", "전체"), induction.now.tabs.map { it.label })
        assertEquals(
            listOf("ih", "one_eq_succ_zero", "two_eq_succ_one", "add_zero", "add_succ", "add_one"),
            induction.now.currentTab!!.cards.map { it.name },
        )
        assertEquals("귀납", induction.now.tabs.first { it.id == Hand.HYP }.cards.single().origin)

        // 최근 월드의 묶음이 앞에 온다.
        val later = open("add.5")
        assertEquals(listOf("이 월드", "가정", "add", "전체"), later.now.tabs.map { it.label })
        assertEquals("덧셈 1", later.card("zero_add").origin)
        assertEquals(Hand.RULE_ORIGIN, later.card("three_eq_succ_two").origin)
    }

    /** 조립대와 입력창은 같은 한 줄을 본다 */
    @Test
    fun trayAndInputStayInSync() = runTest {
        val session = open("seed.1") // 2 = succ (succ 0)
        session.submit("rw [two_eq_succ_one]") // succ 1 = succ (succ 0)
        session.onInputChanged("")
        assertEquals("", session.now.input)

        session.selectTactic("rw")
        assertEquals("rw [☐]", session.now.input)
        assertEquals(Messages.PUT_CARD, session.now.message?.text)
        session.putCard(session.card("one_eq_succ_zero"))
        assertEquals("rw [one_eq_succ_zero]", session.now.input)
        // 카드가 바꿔 쓸 부분: succ 1 = succ (succ 0) 의 1
        assertEquals("1", session.now.goals.first().target.at(session.now.highlight!!))
        session.setReverse(true)
        assertEquals("rw [← one_eq_succ_zero]", session.now.input)
        assertEquals("succ 0", session.now.goals.first().target.at(session.now.highlight!!))

        // 같은 택틱 카드를 다시 누르면 비워진다.
        session.selectTactic("rw")
        assertTrue(session.now.draft.isEmpty)
        assertEquals("", session.now.input)

        // 손패 카드를 먼저 눌러도 rw 가 함께 골라진다.
        session.putCard(session.card("one_eq_succ_zero"))
        assertEquals("rw [one_eq_succ_zero]", session.now.input)

        // 입력창을 고치면 조립대가 따라 바뀐다.
        session.onInputChanged("rw [<- one_eq_succ_zero]")
        assertEquals(TacticDraft.RW, session.now.draft.tactic)
        assertTrue(session.now.draft.reverse)
        session.onInputChanged("rf")
        assertEquals("rf", session.now.draft.raw)
        session.onInputChanged("rfl")
        assertEquals(TacticDraft.RFL, session.now.draft.tactic)
        session.onInputChanged("")
        assertTrue(session.now.draft.isEmpty)

        // 잠긴 택틱 카드는 눌러도 조립대에 올라가지 않는다. 어느 월드 몇 번 판에서 열리는지 알려 준다.
        session.selectTactic("induction")
        assertTrue(session.now.draft.isEmpty)
        assertTrue(session.now.tactics.first { it.name == "induction" }.locked)
        val opens = worlds.stages.first { "induction" in it.tactics }
        val message = session.now.message?.text.orEmpty()
        assertTrue(message, message.contains(worlds.worlds.first { it.id == opens.world }.name))
        assertTrue(message, message.contains(worlds.stageNumber(opens.id)))
    }

    /** 조립대의 × 는 넣은 카드와 택틱, 입력줄을 한 번에 비우고 둔 수는 건드리지 않는다 */
    @Test
    fun clearingTheTrayEmptiesTheDraftOnly() = runTest {
        val session = open("seed.1")
        session.submit("rw [two_eq_succ_one]")
        val log = session.now.log
        val goal = session.now.goals.first().target

        session.putCard(session.card("one_eq_succ_zero"))
        session.setReverse(true)
        assertEquals("rw [← one_eq_succ_zero]", session.now.input)
        session.clearDraft()
        assertTrue(session.now.draft.isEmpty)
        assertEquals("", session.now.input)
        assertEquals(log, session.now.log)
        assertEquals(goal, session.now.goals.first().target)

        // 직접 친 줄도 비운다.
        session.onInputChanged("rf")
        session.clearDraft()
        assertTrue(session.now.draft.isEmpty)
        assertEquals("", session.now.input)

        // 비어 있을 때 눌러도 아무 일도 없다.
        session.clearDraft()
        assertTrue(session.now.draft.isEmpty)
    }

    /**
     * 거꾸로 쓴 mul_zero 는 `0` 을 `□ * 0` 으로 바꾸는데 그 `□` 가 정해지지 않는다(정수론 2 에서 `a ∣ ?m.4 * 0` 이 보이던 수).
     * 그대로 두면 서버가 받지 않고, 목표에서 수를 고르면 그 수가 카드에 적힌다
     */
    @Test
    fun aCardThatLeavesANumberOpenAsksWhichNumber() = runTest {
        val session = open("mul.2") // ⊢ 0 * a = 0
        session.putCard(session.card("mul_zero"))
        session.setReverse(true)
        assertEquals("rw [← mul_zero]", session.now.input)
        assertTrue(session.now.placesPickable)
        assertTrue(session.now.placesByArgs)
        assertEquals(Messages.pickValue(null), session.now.message?.text)
        val target = session.now.goals.first().target
        // 고를 것은 식 안의 서로 다른 수다. 같은 수(`0` 둘)는 한 번만 나온다.
        assertEquals(listOf("0 * a", "0", "a"), session.now.places.map { target.at(it) })

        // 고르지 않고 적용하면 목표는 그대로이고, 수를 고르라는 말이 나온다.
        session.apply()
        assertEquals("0 * a = 0", session.now.goals.first().target)
        assertTrue(session.now.log.isEmpty())
        assertEquals(session.now.message?.detail, GameText["error.value_needed"], session.now.message?.text)

        session.pickPlace(2)
        assertEquals("rw [← mul_zero a]", session.now.input)
        session.apply()
        assertEquals("a * 0 * a = a * 0", session.now.goals.first().target)
        assertEquals(listOf("rw [← mul_zero a]"), session.now.log)
    }

    /** ∃ 가 처음 보이는 판(군 12)에서 그 기호를 읽는 법이 한 번 뜬다. ∃ 가 없는 판에서는 뜨지 않는다. */
    @Test
    fun existsIsExplainedWhereItFirstShows() = runTest {
        // 월드를 놓인 순서대로 따라갈 때 ∃ 가 처음 보이는 판은 군 12 다.
        val first = worlds.worlds.flatMap { it.stages }.map(::stage).first(Tips::showsExists)
        assertEquals("group.12", first.id)

        val session = open("group.12") // ⊢ ∃ x, a * x = b
        val tip = session.now.intro.single { it.id == Tips.EXISTS_ID }
        assertTrue(Tips.isTip(tip))
        assertTrue(tip.about.isNotBlank())
        assertTrue(open("group.11").now.intro.none { it.id == Tips.EXISTS_ID })
        assertTrue(open("inequality.1").now.intro.none { it.id == Tips.EXISTS_ID }) // a ≤ a + b: use 는 있지만 ∃ 는 안 보인다
    }

    /** 군 월드의 첫 판에서는 군이 무엇인지가 규칙 카드보다 먼저, 들어올 때마다 뜬다. 다른 월드에서는 뜨지 않는다. */
    @Test
    fun groupIsExplainedOnEnteringItsWorld() = runTest {
        val first = open("group.1")
        assertEquals(Tips.GROUP_ID, first.now.intro.first().id)
        assertTrue(first.now.intro.any { it.kind == org.comseung.mylean.core.model.CardKind.SEED })
        assertTrue(open("group.12").now.intro.any { it.id == Tips.GROUP_ID }) // 하던 사람에게도 한 번
        assertTrue(open("hom.1").now.intro.none { it.id == Tips.GROUP_ID })
        assertTrue(open("add.1").now.intro.none { it.id == Tips.GROUP_ID })

        // 설명을 닫은 뒤: 첫 판에서는 들어올 때마다 다시 뜨고(규칙 카드는 다시 안 뜬다), 다른 군 판에서는 안 뜬다.
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        suspend fun openWith(id: String) = ProofSession(RewritingEngine.forStage(worlds, stage(id)), worlds, stage(id), store = store).also { it.open() }
        openWith("group.1").dismissIntro()
        assertEquals(listOf(Tips.GROUP_ID), openWith("group.1").now.intro.map { it.id })
        assertTrue(openWith("group.2").now.intro.none { it.id == Tips.GROUP_ID })
    }

    /** 대수 나무의 낯선 말(닮은 꼴, 핵, 상, 켤레, 교환자, 환)은 그 말이 나오는 판에서 설명이 뜬다. 자연수와 논리 나무에는 처음 보는 기호 둘(∣, ⊆)에만 있다. */
    @Test
    fun algebraConceptsAreExplainedWhereTheyAppear() = runTest {
        fun tips(id: String, seen: Set<String> = emptySet()) =
            Tips.concepts(worlds, stage(id), seen).map { it.id }
        assertEquals(listOf("tip.group"), tips("group.1"))
        assertEquals(listOf("tip.conjugate"), tips("group.13", seen = setOf("tip.group")))
        assertEquals(listOf("tip.hom"), tips("hom.1"))
        assertEquals(listOf("tip.kernel"), tips("hom.6", seen = setOf("tip.hom")))
        assertEquals(listOf("tip.image"), tips("hom.14", seen = setOf("tip.hom")))
        assertEquals(listOf("tip.commutator"), tips("commute.9"))
        assertEquals(listOf("tip.ring"), tips("plus.1"))
        assertEquals(listOf("tip.field"), tips("field.1"))
        // 판에 드는 설명: 그 말이 처음 나오는 판에서는 본 뒤에도, 뒤의 판에서는 못 본 사람에게만.
        assertEquals(listOf("tip.conjugate"), tips("group.13", seen = setOf("tip.group", "tip.conjugate")))
        assertEquals(listOf("tip.kernel"), tips("hom.6", seen = setOf("tip.hom", "tip.kernel")))
        assertEquals(listOf("tip.conjugate"), tips("commute.7"))
        assertEquals(emptyList<String>(), tips("commute.7", seen = setOf("tip.conjugate")))
        // ∃ 도 같다: 군 12 에서는 들어올 때마다, 닮은 꼴 14 에서는 못 본 사람에게만.
        assertTrue(Tips.explainsExists(worlds, stage("group.12"), setOf(Tips.EXISTS_ID)))
        assertTrue(Tips.explainsExists(worlds, stage("hom.14"), emptySet()))
        assertFalse(Tips.explainsExists(worlds, stage("hom.14"), setOf(Tips.EXISTS_ID)))
        assertFalse(Tips.explainsExists(worlds, stage("group.11"), emptySet()))
        // 월드에 드는 설명: 첫 판은 본 뒤에도, 다른 판은 못 본 사람에게만.
        assertEquals(listOf("tip.hom"), tips("hom.1", seen = setOf("tip.hom")))
        assertEquals(listOf("tip.hom"), tips("hom.3"))
        assertEquals(emptyList<String>(), tips("hom.3", seen = setOf("tip.hom")))

        // 설명이 가리키는 판은 모두 콘텐츠에 있고, 글은 비어 있지 않다.
        val seenAll = worlds.stages.flatMap { Tips.concepts(worlds, it, emptySet()) }
        assertEquals(setOf("tip.group", "tip.conjugate", "tip.hom", "tip.kernel", "tip.image", "tip.commutator", "tip.ring", "tip.field", "tip.subset", "tip.function", "tip.injective", "tip.undo", "tip.surjective", "tip.setvalued", "tip.dvd", "tip.prime", "tip.factorial", "tip.excluded", "tip.primefactor", "tip.vector", "tip.linmap", "tip.nullspace", "tip.eigen", "tip.derivative", "tip.second", "tip.trig", "tip.expfn", "tip.diffeq", "tip.chainrule", "tip.inverse", "tip.even", "tip.addition", "tip.halfangle", "tip.trigder", "tip.event", "tip.complement", "tip.probability", "tip.conditional", "tip.independent", "tip.expectation", "tip.variance", "tip.covariance", "tip.less", "tip.lesseq", "tip.positive", "tip.half", "tip.absolute", "tip.limit", "tip.limprove", "tip.limuse", "tip.limlaw", "tip.limmul", "tip.continuous", "tip.compose", "tip.derivative", "tip.dermul", "tip.calc", "tip.dfun"), seenAll.map { it.id }.toSet())
        assertTrue(seenAll.all { it.name.isNotBlank() && it.about.isNotBlank() && Tips.isTip(it) })
        val algebra = worlds.worlds.filter { it.tree == "algebra" }.map { it.id }.toSet()
        // 대수 나무 밖에는 셋뿐이다: 정수론의 ∣(월드에 드는 설명), 부분집합 목표를 여는 법(집합 7: intro 가 원소를 받는다), 함수 월드(함수, 단사, 전사). 택틱의 본보기도 함께 뜬다.
        val outside = worlds.stages.filter { it.world !in algebra && Tips.concepts(worlds, it, emptySet()).isNotEmpty() }
        assertEquals(setOf("integer", "set", "fn", "prime", "factor", "vec", "linmap", "deriv", "wave", "event", "chance", "cond", "expect", "less", "posit", "abs", "limit", "limlaw", "limmul", "cont", "der", "chain", "link", "angle", "trig"), outside.map { it.world }.toSet())
        assertEquals(listOf("set.7"), outside.filter { it.world == "set" }.map { it.id })
        assertEquals(listOf("tip.dvd"), tips("integer.1", seen = setOf("tip.dvd")))
        assertEquals(listOf("tip.dvd"), tips("integer.4"))
        assertEquals(emptyList<String>(), tips("integer.4", seen = setOf("tip.dvd")))
        assertEquals("use b", Tips.concepts(worlds, stage("integer.1"), emptySet()).single().example.tactic)
        val subset = Tips.concepts(worlds, stage("set.7"), setOf("tip.subset")).single()
        assertEquals("intro", subset.example.tactic)
    }

    /** 입문 4: 카드 방향이 목표에 맞지 않으면 ← 를 알려 주고, ← 를 켜면 안내가 사라진다. ← 설명은 그 판에서 한 번 뜬다 */
    @Test
    fun reverseIsExplainedWhereItIsFirstNeeded() = runTest {
        val session = open("intro.4") // h1 : a = b, h2 : a = c ⊢ b = c
        assertTrue(session.now.intro.any { it.id == Tips.REVERSE_ID })
        assertTrue(open("intro.3").now.intro.none { it.id == Tips.REVERSE_ID })

        val h1 = session.now.tabs.flatMap { it.cards }.first { it.name == "h1" }
        session.putCard(h1)
        assertEquals(Messages.tryReverse(missing = "a", present = "b"), session.now.message?.text)
        session.setReverse(true)
        assertNull(session.now.message)
        session.setReverse(false)
        assertEquals(Messages.tryReverse(missing = "a", present = "b"), session.now.message?.text)

        // 맞는 방향으로 두면 안내 없이 진행된다.
        session.setReverse(true)
        session.apply()
        assertNull(session.now.message)
        assertEquals("a = c", session.now.goals.single().target)
    }

    /** 가정을 대상으로 고르면 at h 가 붙는다. 함의 숲 2 에서 배우기 전에는 서버가 막고, 그 까닭을 쉬운 말로 알린다 */
    @Test
    fun rewritesAtAHypothesis() = runTest {
        val session = open("add.1")
        session.submit("induction n")
        session.submit("rw [add_zero]")
        session.submit("rfl")
        session.selectTactic("rw")
        session.putCard(session.card("add_succ"))
        session.setTarget(Location.Hyp("ih"))
        assertEquals("rw [add_succ] at ih", session.now.input)
        assertNull(session.now.highlight)
        session.apply()
        assertEquals("가정을 바꿔 쓰는 수(rw … at)는 함의 숲에서 배웁니다. 지금은 목표만 바꿔 쓸 수 있습니다.", session.now.message?.text)
        // 배우기 전에는 대상 토글도 나오지 않는다. 위의 줄은 입력창으로 쳤을 때의 길이다.
        assertEquals(emptyList<String>(), session.now.targets)

        // 함의 숲 2: h : a + 0 = b ⊢ a = b. 가정을 다듬은 뒤 그대로 내민다.
        val forest = open("implication.2")
        assertEquals(listOf("h"), forest.now.targets)
        forest.selectTactic("rw")
        forest.putCard(forest.card("add_zero"))
        forest.setTarget(Location.Hyp("h"))
        assertEquals("rw [add_zero] at h", forest.now.input)
        forest.apply()
        assertNull(forest.now.message)
        assertEquals("a = b", forest.now.goals.single().hyps.first { it.name == "h" }.type)
        forest.selectTactic("exact")
        assertEquals("exact ☐", forest.now.input)
        forest.putCard(forest.card("h"))
        forest.apply()
        assertEquals(1, forest.now.clear?.stars)
    }

    /** 플레이어가 풀어 둔 택틱을 더해 열면 앞 월드의 판에도 그 단추가 생긴다. 판의 버전은 달라지지 않는다 */
    @Test
    fun unlockedTacticsShowInEarlierStages() = runTest {
        val stage = stage("seed.2")
        assertEquals(listOf("rfl", "rw", "induction"), open("seed.2").now.tactics.map { it.name })
        assertTrue(open("seed.2").now.tactics.first { it.name == "induction" }.locked)
        val allowed = stage.tactics + listOf("induction", "nth_rw", "exact", "at", "intro", "apply")
        val grown = ProofSession(RewritingEngine(worlds), worlds, stage, allowed = allowed).also { it.open() }
        assertEquals(listOf("rfl", "rw", "induction", "exact", "intro", "apply"), grown.now.tactics.map { it.name })
        assertTrue(grown.now.tactics.none { it.locked })
        assertEquals(allowed, grown.now.allowed)
        // 새로 배우는 택틱으로 짚어 주는 것은 콘텐츠의 순서로만 정한다. 들고 온 택틱은 새 것이 아니다.
        assertEquals(open("seed.2").now.newTactics, grown.now.newTactics)
        assertEquals(stage, grown.now.stage)
    }

    /** 함의 숲의 단추는 배운 판부터 보이고, 등식이 아닌 카드를 탭하면 apply 에 올라간다 */
    @Test
    fun forestTacticsAppearWhenLearned() = runTest {
        assertEquals(listOf("rfl", "rw", "induction"), open("mul.10").now.tactics.map { it.name })
        assertEquals(listOf("rfl", "rw", "induction", "exact"), open("implication.1").now.tactics.map { it.name })
        // 함의 숲 6: h1 : a = 0 → b = 0, h2 : b = 0 → c = 0, h : a = 0 ⊢ c = 0
        val path = open("implication.6")
        assertEquals(listOf("rfl", "rw", "induction", "exact", "intro", "apply"), path.now.tactics.map { it.name })
        // use 는 함의 숲의 단추보다 앞에 선다. 줄 끝에 두면 새 단추가 생기는 판에서 화면 밖으로 밀린다.
        assertEquals(
            listOf("rfl", "rw", "induction", "use", "exact", "intro", "apply", "contradiction", "cases", "left", "right", "set"),
            open("inequality.4").now.tactics.map { it.name },
        )
        assertTrue(path.now.tactics.none { it.locked })
        assertEquals(listOf("h1", "h2", "h"), path.now.applyTargets)
        // 화살표 가정은 rw 에 넣을 수 없으니, 탭하면 apply 의 슬롯으로 간다.
        assertFalse(path.card("h1").rewritable)
        assertTrue(path.card("h").rewritable)
        path.putCard(path.card("h1"))
        assertEquals("apply h1", path.now.input)
        path.setTarget(Location.Hyp("h"))
        assertEquals("apply h1 at h", path.now.input)
        // 입력창에 친 줄도 같은 조립대가 된다.
        val typed = open("implication.6")
        typed.onInputChanged("apply h1 at h")
        assertEquals(path.now.draft, typed.now.draft)
        path.apply()
        assertEquals("b = 0", path.now.goals.single().hyps.first { it.name == "h" }.type)
        // 슬롯이 빈 채로 적용하면 카드를 넣으라고 알린다.
        path.selectTactic("exact")
        path.apply()
        assertEquals(Messages.EMPTY_SLOT, path.now.message?.text)
        // 화살표 카드(succ_inj)도 손패에 있다.
        assertFalse(path.card("succ_inj").rewritable)
    }

    /** 모양이 맞지 않는 exact 와 apply 는 종류(mismatch)에 맞는 문장이 된다 */
    @Test
    fun mismatchesGetPlainMessages() = runTest {
        val session = open("implication.1") // h1 : a = b, h2 : a + b = c ⊢ a + b = c
        session.selectTactic("exact")
        session.putCard(session.card("h1"))
        session.apply()
        assertEquals("h1은(는) 목표와 일치하지 않습니다. exact에는 목표와 일치하는 것만 넣을 수 있습니다.", session.now.message?.text)
        assertTrue(session.now.message!!.bad)
        assertTrue(session.now.log.isEmpty())
        val at = TacticCommand.Apply(TermRef.Hyp("h2"), Location.Hyp("h"))
        assertEquals(
            "h2의 입구가 가정 h과(와) 맞지 않습니다. 화살표의 왼쪽이 h과(와) 같아야 합니다.",
            Messages.describe(EngineError(ErrorKind.MISMATCH, "m"), at, emptyList()).text,
        )
        // "같지 않다" 카드를 "같다" 목표에 대면 모양이 아니라 뜻이 어긋났다고 알려 준다. 가정에 댈 때와 ≠ 목표에는 보통 문장이다.
        val ne = HandCard("MyNat.ne_succ_self", HandCardKind.THEOREM, "ne_succ_self", "a ≠ succ a", "", "")
        val onGoal = TacticCommand.Apply(TermRef.Card("ne_succ_self"), Location.Goal)
        assertEquals(
            "ne_succ_self은(는) \"같지 않다\"(≠)는 카드라서 \"같다\"(=)는 목표를 증명할 수 없습니다. 가정에 대면 그 가정을 False(거짓)로 바꿀 수 있습니다.",
            Messages.describe(EngineError(ErrorKind.MISMATCH, "m"), onGoal, listOf(ne), "0 = succ 0").text,
        )
        assertEquals(
            "ne_succ_self의 끝이 목표와 맞지 않습니다. apply는 화살표의 오른쪽이 목표와 같아야 합니다.",
            Messages.describe(EngineError(ErrorKind.MISMATCH, "m"), onGoal, listOf(ne), "1 ≠ 2").text,
        )
        assertEquals(
            "받을 화살표가 없습니다. intro는 목표가 화살표(→)나 ≠일 때 씁니다.",
            Messages.describe(EngineError(ErrorKind.OTHER, "m"), TacticCommand.Intro(), emptyList()).text,
        )
        assertEquals(
            "이 변수에는 이미 귀납법을 쓰는 중입니다. 귀납 가정 ih를 써 보세요.",
            Messages.describe(EngineError(ErrorKind.OTHER, "m", name = "induction"), TacticCommand.Induction("k"), emptyList()).text,
        )
    }

    /** 검사기가 멈춰서 다시 켠 수는 "다른 수를 써 보라"고 하지 않는다. 수가 틀린 것이 아니다 */
    @Test
    fun restartedEngineAsksToPlayTheSameMoveAgain() {
        val again = "검사기가 잠깐 멈춰서 다시 켰습니다. 같은 수를 한 번 더 눌러 주세요."
        val stalled = EngineError(ErrorKind.TIMEOUT, "${RecoveringProofEngine.RESTARTED}: did not answer in time: x")
        val died = EngineError(ErrorKind.OTHER, "${RecoveringProofEngine.RESTARTED}: stopped twice on this request: x")
        assertEquals(again, Messages.describe(stalled, TacticCommand.Rfl, emptyList()).text)
        assertEquals(again, Messages.describe(died, TacticCommand.Intro(), emptyList()).text)
        // Lean 이 스스로 끊은 수(3초, 연산량)는 예전 문장 그대로다.
        assertEquals(
            "시간 초과로 중단했습니다. 다른 수를 써 보세요.",
            Messages.describe(EngineError(ErrorKind.TIMEOUT, "stopped after 3000 ms"), TacticCommand.Rfl, emptyList()).text,
        )
    }

    /** 입력창 위 한 줄: 기호 키, 이름을 치면 자동완성 */
    @Test
    fun commandBarSuggestsNames() = runTest {
        val session = open("seed.5")
        assertEquals(CommandBar.symbols, session.now.bar)
        session.onInputChanged("rw [ad")
        assertEquals(listOf("add_zero", "add_succ", "add_one"), session.now.bar.map { it.label })
        session.insert(session.now.bar.first { it.label == "add_one" })
        assertEquals("rw [add_one", session.now.input)
        session.insert(session.now.bar.first { it.label == "]" })
        assertEquals("rw [add_one]", session.now.input)
        assertEquals(listOf(TermRef.Card("add_one")), session.now.draft.rules.map { it.term })
        // rw 를 치는 중에는 후보를 띄우지 않는다.
        session.onInputChanged("rw")
        assertEquals(CommandBar.symbols, session.now.bar)
    }

    /** 나갈 때 Lean 의 상태를 모두 버린다 */
    @Test
    fun closingReleasesEveryState() = runTest {
        val engine = RewritingEngine(worlds)
        val session = ProofSession(engine, worlds, stage("seed.2"))
        session.open()
        session.submit("rw [add_zero]")
        session.undo()
        session.submit("rw [add_zero]")
        assertTrue(engine.liveStates >= 2)
        session.close()
        assertEquals(0, engine.liveStates)
    }

    /** 맞는 자리가 여러 곳이면 목표의 자리를 탭해 한 곳만 고른다. 앱이 보내는 줄은 nth_rw 가 된다 */
    @Test
    fun pickingAPlaceSendsNthRw() = runTest {
        val session = open("add.4") // 2 + 2 = 4
        session.selectTactic("rw")
        session.putCard(session.card("two_eq_succ_one"))
        val target = session.now.goals.first().target
        assertEquals("rw [two_eq_succ_one]", session.now.input)
        assertTrue(session.now.placesPickable)
        assertEquals(2, session.now.places.size)
        assertEquals(session.now.places, session.now.highlights)
        assertEquals(listOf("2", "2"), session.now.places.map { target.at(it) })
        assertEquals(Messages.pickPlace(2), session.now.message?.text)

        session.pickPlace(1)
        assertEquals("nth_rw 2 [two_eq_succ_one]", session.now.input)
        assertEquals(listOf(session.now.places[1]), session.now.highlights)
        // 고른 자리를 다시 누르면 고르기를 푼다.
        session.pickPlace(1)
        assertEquals("rw [two_eq_succ_one]", session.now.input)
        assertEquals(2, session.now.highlights.size)

        session.pickPlace(1)
        session.apply()
        assertNull(session.now.message)
        assertEquals("2 + succ 1 = 4", session.now.goals.single().target)
        assertEquals(listOf("nth_rw 2 [two_eq_succ_one]"), session.now.log)
        for (line in stage("add.4").solution.drop(1)) session.submit(line)
        assertEquals(1, session.now.clear?.stars)
    }

    /**
     * 카드가 목표의 서로 다른 식 여러 곳에 맞으면 바꿀 식을 탭해 고른다. 카드에 그 식에 맞는 인자가 채워진다.
     * 덧셈 7·8·9 의 `rw [add_comm b c]` 를 카드만으로 만드는 길이다(7단계).
     */
    @Test
    fun pickingAnExpressionFillsTheCardArguments() = runTest {
        val session = open("add.7") // a + b + c = a + c + b
        session.submit("rw [add_assoc]")
        val target = session.now.goals.first().target
        assertEquals("a + (b + c) = a + c + b", target)
        session.selectTactic("rw")
        session.putCard(session.card("add_comm"))
        assertEquals("rw [add_comm]", session.now.input)
        assertTrue(session.now.placesPickable)
        assertTrue(session.now.placesByArgs)
        assertEquals(listOf("a + (b + c)", "b + c", "a + c + b", "a + c"), session.now.places.map { target.at(it) })
        // 고르기 전에는 Lean 처럼 맨 앞 식이 바뀐다.
        assertEquals(listOf("a + (b + c)"), session.now.highlights.map { target.at(it) })
        assertEquals(Messages.pickExpression(4), session.now.message?.text)

        session.pickPlace(1)
        assertEquals("rw [add_comm b c]", session.now.input)
        assertEquals(1, session.now.pickedPlace)
        assertEquals(listOf("b + c"), session.now.highlights.map { target.at(it) })
        // 고른 뒤에도 자리 목록은 그대로여서 다른 식으로 바꿔 고를 수 있다.
        assertEquals(4, session.now.places.size)
        session.pickPlace(0)
        assertEquals("rw [add_comm a (b + c)]", session.now.input)
        // 고른 자리를 다시 누르면 고르기를 푼다.
        session.pickPlace(0)
        assertEquals("rw [add_comm]", session.now.input)
        assertNull(session.now.pickedPlace)

        session.pickPlace(1)
        session.apply()
        assertNull(session.now.message)
        assertEquals("a + (c + b) = a + c + b", session.now.goals.single().target)
        session.submit("rw [← add_assoc]")
        session.submit("rfl")
        assertEquals(1, session.now.clear?.stars)
        assertEquals(stage("add.7").solution, session.now.log)
    }

    /** 자리 고르기를 배우기 전(씨앗)에는 카드가 여러 식에 맞아도 고르게 하지 않는다. 화면이 전과 같다 */
    @Test
    fun expressionsArePickableOnlyAfterNthRwIsTaught() = runTest {
        val session = open("seed.2")
        session.selectTactic("rw")
        session.putCard(session.card("add_zero"))
        assertFalse(session.now.placesPickable)
        assertFalse(session.now.placesByArgs)
        assertEquals("rw [add_zero]", session.now.input)
    }

    /** 처음 깬 판의 보상 카드만 클리어 화면이 새 카드로 소개한다. 다시 풀면 보상은 있지만 새 카드는 없다 */
    @Test
    fun onlyAFirstClearIntroducesItsCard() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        repeat(2) { round ->
            val session = ProofSession(RewritingEngine(worlds), worlds, stage("seed.4"), store = store)
            session.open()
            for (line in stage("seed.4").solution) session.submit(line)
            val clear = session.now.clear!!
            assertEquals(listOf("MyNat.add_one"), clear.rewards.map { it.id })
            assertEquals("$round 번째", if (round == 0) listOf("MyNat.add_one") else emptyList(), clear.newCards.map { it.id })
        }
    }

    /** 월드 보스를 깨면 "다음"이 방금 열린 월드의 첫 판이다. 연 월드가 아직 없으면 다음이 없다 */
    @Test
    fun aWorldBossLeadsIntoTheWorldItOpens() = runTest {
        val expected = mapOf(
            "intro.5" to "seed.1", "seed.5" to "add.1", "add.9" to "add.tidy", "add.tidy" to "add.c1", "add.c1" to "add.c2", "add.c5" to null, "seed.2" to "seed.3",
            "mul.9" to "pow.10", "pow.11" to "mul.vine", "mul.10" to "mul.c1", "mul.c5" to null, "pow.two_roads" to "pow.12", "pow.5" to "pow.two_pow_succ", "pow.14" to "pow.c2", "pow.c4" to "pow.c1", "pow.c1" to "pow.c5", "pow.c5" to null,
        )
        for ((id, next) in expected) {
            val session = open(id)
            for (line in stage(id).solution) session.submit(line)
            assertEquals(id, next, session.now.clear?.next?.id)
        }
    }

    /**
     * 끝낸 월드에 업데이트로 끼어든 새 판을 깨면, "다음"은 이미 깬 판이 아니라 그 월드의 또 다른 새 판이다.
     * 더 없으면 정원으로 돌아간다(next 가 null).
     */
    @Test
    fun afterANewStageTheNextIsAnotherNewStageOrTheGarden() = runTest {
        suspend fun nextAfter(id: String, cleared: List<String>): String? {
            val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
            for (c in cleared) {
                store.recordClear(
                    org.comseung.mylean.core.model.progress.StageRecord(c, stage(c).par, hintUsed = false, script = stage(c).solution, contentVersion = worlds.contentVersion, clearedAt = 0),
                )
            }
            val session = ProofSession(RewritingEngine.forStage(worlds, stage(id)), worlds, stage(id), store = store).also { it.open() }
            for (line in stage(id).solution) session.submit(line)
            return session.now.clear?.next?.id
        }
        val add = worlds.worlds.first { it.id == "add" }.stages.filter { stage(it).kind != org.comseung.mylean.core.model.StageKind.CHALLENGE }
        val mul = worlds.worlds.first { it.id == "mul" }.stages.filter { stage(it).kind != org.comseung.mylean.core.model.StageKind.CHALLENGE }
        // 덧셈을 보스까지 깬 사람에게 연습 판 하나가 새로 생겼다. 깨고 나면 갈 새 판이 없으니 정원으로.
        assertEquals(null, nextAfter("add.three_add_one", add - "add.three_add_one"))
        // 곱셈을 보스까지 깬 사람에게 세 판이 이어서 생겼다. 차례로 이어지고, 마지막 것 뒤에는 정원으로.
        val old = mul - setOf("pow.10", "pow.11", "mul.vine")
        assertEquals("pow.11", nextAfter("pow.10", old))
        assertEquals("mul.vine", nextAfter("pow.11", old + "pow.10"))
        assertEquals(null, nextAfter("mul.vine", old + "pow.10" + "pow.11"))
        // 새 판 사이에 깬 판이 끼어 있으면 건너뛴다.
        assertEquals("add.5", nextAfter("add.three_add_one", add - "add.three_add_one" - "add.5"))
        assertEquals("add.7", nextAfter("add.three_add_one", add - "add.three_add_one" - "add.7"))
        // 도전 판도 그렇다: 예전에 깬 도전 판(pow.c1)은 지나고 남은 도전 판으로, 더 없으면 정원으로.
        val pow = worlds.worlds.first { it.id == "pow" }.stages.filter { stage(it).kind != org.comseung.mylean.core.model.StageKind.CHALLENGE }
        assertEquals("pow.c5", nextAfter("pow.c4", pow + "pow.c1"))
        assertEquals(null, nextAfter("pow.c4", pow + "pow.c1" + "pow.c5"))
        assertEquals("pow.c1", nextAfter("pow.c4", pow))
        // 다시 푸는 판은 예전대로 바로 다음 판이다.
        assertEquals("add.5", nextAfter("add.three_add_one", add))
    }

    /** nth_rw 를 배우기 전에는 맞는 자리가 여러 곳이어도 전부 칠하기만 하고 고르게 하지 않는다 */
    @Test
    fun placesArePickableOnlyAfterNthRwIsTaught() = runTest {
        val session = open("seed.5") // 1 + 1 = 2
        session.selectTactic("rw")
        session.putCard(session.card("one_eq_succ_zero"))
        assertEquals(2, session.now.highlights.size)
        assertFalse(session.now.placesPickable)
        assertEquals(emptyList<List<Int>>(), session.now.places)
        session.pickPlace(1)
        assertEquals("rw [one_eq_succ_zero]", session.now.input)
        session.apply()
        assertEquals("succ 0 + succ 0 = 2", session.now.goals.single().target)
    }

    /** 처음 받는 규칙 카드와 택틱 카드는 한 번 설명하고, 닫으면 다시 보여 주지 않는다 */
    @Test
    fun newRuleCardsAreIntroducedOnce() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        fun session(id: String) = ProofSession(RewritingEngine(worlds), worlds, stage(id), store = store)

        val rfl = session("intro.1").also { it.open() }
        assertEquals(listOf("rfl"), rfl.now.intro.map { it.id })
        assertTrue(rfl.now.intro.single().about.isNotBlank())

        val seed = session("seed.1").also { it.open() }
        assertEquals(listOf("MyNat.one_eq_succ_zero", "MyNat.two_eq_succ_one"), seed.now.intro.map { it.id })
        assertTrue(seed.now.intro.all { !it.example.isEmpty })
        seed.dismissIntro()
        assertEquals(emptyList<String>(), seed.now.intro.map { it.id })

        // 다시 열어도, 다른 세션에서 열어도 이미 본 설명은 나오지 않는다.
        seed.open()
        assertEquals(emptyList<String>(), seed.now.intro.map { it.id })
        assertEquals(emptyList<String>(), session("seed.1").also { it.open() }.now.intro.map { it.id })
        assertEquals(listOf("rfl"), session("intro.1").also { it.open() }.now.intro.map { it.id })
        // 증명해서 얻는 카드(add_one)는 설명 카드로 띄우지 않는다. 그것은 클리어 화면이 보여 준다.
        assertEquals(listOf("MyNat.add_zero"), session("seed.2").also { it.open() }.now.intro.map { it.id })
        assertEquals(emptyList<String>(), session("seed.5").also { it.open() }.now.intro.map { it.id })
    }

    /** 택틱 카드는 저마다 어느 한 판에서 처음 생기고, 그 판의 택틱 줄에 그 단추가 있다 */
    @Test
    fun everyTacticIsNewInExactlyOneStage() {
        val firstSeen = LinkedHashMap<String, String>()
        for (stage in worlds.stages) {
            val fresh = newTacticsOf(worlds, stage)
            for (name in fresh) assertNull("$name 이 ${stage.id} 에서 또 새로 생김", firstSeen.put(name, stage.id))
            val session = ProofSession(RewritingEngine(worlds), worlds, stage)
            // `cases_or` 와 `cases_and` 는 단추가 없고 `cases` 단추를 다시 빛낸다.
            val shown = fresh.map { if (it == TacticDraft.CASES_OR || it == TacticDraft.CASES_AND) TacticDraft.CASES else it }.toSet()
            assertEquals(stage.id, shown, session.state.value.newTactics)
            // 택틱 줄에 서는 것(`nth_rw`, `at` 처럼 단추가 없는 카드는 빼고)은 그 판의 줄에 있다.
            val row = session.state.value.tactics.map { it.name }
            for (name in fresh) if (name in ROW_BUTTONS) assertTrue("${stage.id} 의 줄에 $name 이 없음", name in row)
        }
        assertEquals("rfl", firstSeen.entries.first().key)
        assertEquals("implication.4", firstSeen["apply"])
        assertEquals("cancel.1", firstSeen["contradiction"])
        assertEquals("cancel.2", firstSeen["cases"])
        assertEquals("inequality.1", firstSeen["use"])
        assertEquals(worlds.stages.flatMap { it.tactics }.toSet(), firstSeen.keys)
    }

    private val ROW_BUTTONS = setOf("rfl", "rw", "induction", "exact", "intro", "apply", "contradiction", "cases", "use")

    /**
     * 예쁜 표기에서도 고를 자리마다 그 식에만 속한 글자가 있다. 붙여 적은 곱은 곱과 그 안의 수가 함께 자리일 때 가운뎃점으로 적힌다.
     * 자리는 길(path)이라 표기를 바꿔도 같은 식을 가리키고, 고르면 같은 줄이 된다.
     */
    @Test
    fun everyPlaceHasACharacterOfItsOwnInBothNotations() = runTest {
        val session = ProofSession(RewritingEngine.forStage(worlds, stage("pow.c4")), worlds, stage("pow.c4"))
        session.open()
        session.selectTactic("rw")
        session.putCard(session.now.tabs.first { it.id == Hand.ALL }.cards.first { it.name == "mul_comm" })
        val target = session.now.goals.first().target
        val expr = Board.expr(target, session.now.goals.first().tree)!!
        val places = session.now.places
        assertTrue(places.toString(), session.now.placesPickable && places.size >= 4)
        assertEquals("((abc)m)n = amn·bmn·cmn", Board.write(expr, pretty = true).text)
        for (pretty in listOf(false, true)) {
            val written = Board.write(expr, pretty, places)
            for (place in places) {
                val inner = places.filter { it.size > place.size && it.subList(0, place.size) == place }.mapNotNull { written.range(it) }
                val own = written.range(place)!!.filter { c -> written.text[c] != ' ' && inner.none { c in it } }
                assertTrue("${written.text} 의 $place", own.isNotEmpty())
            }
        }
        // 곱 abc 는 (ab)c 다. ab 도 abc 도 자리지만 c 는 abc 에만 속한 글자라서 그대로 붙여 적는다.
        assertEquals("((abc)m)n = amn·bmn·cmn", Board.write(expr, pretty = true, places = places).text)
        // 글자를 안쪽 자리가 다 덮는 곱에만 가운뎃점이 생긴다(거꾸로 쓴 add_zero 처럼 식 안의 수가 모두 자리일 때).
        val sum = Board.expr("a * b + c = d", null)!!
        assertEquals("ab + c = d", Board.write(sum, pretty = true, places = listOf(listOf(0, 0), listOf(0, 0, 0))).text)
        assertEquals("a·b + c = d", Board.write(sum, pretty = true, places = listOf(listOf(0, 0), listOf(0, 0, 0), listOf(0, 0, 1))).text)
    }

    /** 치환(`set`): 단추를 누르면 여러 번 나온 큰 덩어리가 먼저 뜨고, 고르면 가정만 하나 생긴다. 칠판은 `rw` 로 바꾼다 */
    @Test
    fun setNamesALongExpression() = runTest {
        // 소거 4 까지는 단추가 없다.
        assertTrue(open("cancel.4").now.tactics.none { it.name == "set" })
        // h : a + (m + n + m) = m + n + m + 2 ⊢ a = 2
        val session = open("cancel.set")
        assertEquals("set", session.now.tactics.last().name)
        session.selectTactic("set")
        assertTrue(session.now.naming)
        assertEquals("set ☐", session.now.input)
        // 두 번 나온 가장 큰 덩어리만 먼저 보이고, 나머지는 "더 보기" 뒤에 있다. 글자 하나와 숫자는 없다.
        assertEquals(listOf("m + n + m"), session.now.setChoices.map { it.str })
        assertEquals(3, session.now.setHidden)
        session.toggleSetMore()
        assertEquals(listOf("m + n + m", "m + n + m + 2", "a + (m + n + m)", "m + n"), session.now.setChoices.map { it.str })
        assertEquals(0, session.now.setHidden)
        session.toggleSetMore()
        // 빈 칸으로는 둘 수 없다.
        session.apply()
        assertNotNull(session.now.message)
        assertTrue(session.now.log.isEmpty())

        session.pickSet(0)
        assertEquals("set c := m + n + m", session.now.input)
        // 고른 식이 선 자리가 가정 h 에서 두 군데 칠해진다. 목표에는 없다.
        assertEquals(2, session.now.setMarks(Location.Hyp("h")).size)
        assertEquals(emptyList<List<Int>>(), session.now.setMarks(Location.Goal))
        // 다시 누르면 고르기가 풀린다.
        session.pickSet(0)
        assertEquals("set ☐", session.now.input)
        session.pickSet(0)
        session.apply()
        assertNull(session.now.message)
        // 새 글자와 가정만 생기고, 칠판과 다른 가정은 그대로다.
        val goal = session.now.goals.single()
        assertEquals("a = 2", goal.target)
        assertEquals("a + (m + n + m) = m + n + m + 2", goal.hyps.first { it.name == "h" }.type)
        assertEquals("m + n + m = c", goal.hyps.first { it.name == "hc" }.type)

        // 입력줄에 친 줄도 같은 조립대가 된다.
        val typed = open("cancel.set")
        typed.onInputChanged("set c := m + n")
        assertEquals(SetPick("c", "m + n"), typed.now.draft.named)
        // 먼저 보이는 것이 아니어도 고른 식은 버블로 보인다.
        assertEquals(listOf("m + n + m", "m + n"), typed.now.setChoices.map { it.str })
    }

    /**
     * 제한 모드: 깨면 보통 기록과 제한 기록이 함께 남고, 풀던 수는 보통 모드의 것과 따로 둔다.
     * ◆ 는 힌트 없이 기준 수 이하로 깬 판에서만 받는다. 기준을 넘으면 ◇ 다.
     */
    @Test
    fun restrictedRunsKeepTheirOwnRecordAndDraft() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        val stage = stage("seed.5") // 1 + 1 = 2, 기준 3수
        suspend fun session(restricted: Boolean = true) =
            ProofSession(RewritingEngine.forStage(worlds, stage), worlds, stage, store = store, restricted = restricted)

        // 보통 모드에서 한 수 두고 나간다.
        val normal = session(restricted = false).also { it.open() }
        normal.dismissIntro()
        normal.submit(stage.solution.first())
        assertFalse(normal.now.restricted)
        assertNull(normal.now.restrictedCount)
        normal.close()
        assertEquals(listOf("seed.5"), store.drafts().map { it.stageId })

        // 제한 모드로 열면 보통 모드의 풀던 수를 이어받지 않는다.
        val first = session().also { it.open(resume = true) }
        first.dismissIntro()
        assertTrue(first.now.restricted)
        assertEquals(0, first.now.moves)
        assertEquals("0 / 3수", first.now.restrictedCount)
        first.submit("rw [one_eq_succ_zero]")
        assertEquals(setOf("seed.5", "r:seed.5"), store.drafts().map { it.stageId }.toSet())
        first.submit("rw [← one_eq_succ_zero]")
        first.submit("rw [add_one]")
        first.submit("rw [two_eq_succ_one]")
        assertEquals("4수 (기준 3)", first.now.restrictedCount)
        first.submit("rfl")
        val over = first.now.clear!!
        assertEquals(org.comseung.mylean.core.model.progress.RestrictedMark.CLEARED, over.restricted)
        assertEquals("5수 · 기준 3수", over.summary)
        assertEquals("제한 모드 클리어", over.restrictedTitle)
        assertEquals("기준 3수 안에 풀면 ◆ 를 받습니다", over.restrictedNote)
        // 제한 모드로 깬 것은 보통 클리어이기도 하다. 별도 받는다.
        assertEquals(1, over.stars)
        assertEquals(setOf("seed.5", "r:seed.5"), store.records().map { it.stageId }.toSet())
        // 제한 모드의 풀던 수만 지워진다. 보통 모드의 이어 하기는 남는다.
        assertEquals(listOf("seed.5"), store.drafts().map { it.stageId })
        first.close()

        // 기준 수에 다시 깨면 ◆.
        val second = session().also { it.open(resume = true) }
        for (line in stage.solution) second.submit(line)
        val met = second.now.clear!!
        assertEquals(org.comseung.mylean.core.model.progress.RestrictedMark.PAR, met.restricted)
        assertEquals("3수 · 기준 3수", met.summary)
        assertEquals("기준 수 달성", met.restrictedTitle)
        assertNull(met.restrictedNote)
        second.close()

        val progress = org.comseung.mylean.core.model.progress.Progress.compute(worlds, store.records())
        assertEquals(org.comseung.mylean.core.model.progress.RestrictedMark.PAR, progress.restrictedMark("seed.5"))
        assertEquals(3, progress.restricted.getValue("seed.5").moves)
        assertEquals(setOf("seed.5"), progress.cleared)
        assertEquals(3, progress.recordOf("seed.5")?.moves)

        // 보통 모드의 클리어 화면에는 제한 모드의 것이 없다.
        val plain = session(restricted = false).also { it.open() }
        for (line in stage.solution) plain.submit(line)
        assertNull(plain.now.clear?.restricted)
        assertNull(plain.now.clear?.restrictedTitle)
        assertEquals("3수 · 힌트 없이", plain.now.clear?.summary)
    }

    /** 제한 모드에서는 입문 월드에서도 힌트가 ◆ 를 막는다. 처음 누를 때 그 값을 따로 알린다. 별의 규칙은 그대로다 */
    @Test
    fun restrictedHintsCostTheMarkEvenInTheIntroWorld() = runTest {
        val store = org.comseung.mylean.core.model.progress.InMemoryProgressStore()
        val stage = stage("intro.2")
        val session = ProofSession(RewritingEngine.forStage(worlds, stage), worlds, stage, store = store, restricted = true).also { it.open() }
        session.dismissIntro()
        session.hint()
        assertEquals(Messages.RESTRICTED_HINT_COST, session.now.message?.text)
        assertEquals(0, session.now.hintLevel)
        assertFalse(session.now.hintUsed)
        session.hint()
        assertEquals(1, session.now.hintLevel)
        assertFalse(session.now.hintText!!.contains(Messages.HINT_FREE))
        for (line in stage.solution) session.submit(line)
        val clear = session.now.clear!!
        assertEquals(org.comseung.mylean.core.model.progress.RestrictedMark.CLEARED, clear.restricted)
        assertEquals("힌트 없이 기준 ${stage.par}수 안에 풀면 ◆ 를 받습니다", clear.restrictedNote)
        // 입문 월드의 별은 힌트를 봐도 받는다.
        assertEquals(1, clear.stars)
        session.close()

        // 보통 모드의 "별을 받지 못합니다" 안내는 따로 남아 있다.
        val later = stage("seed.3")
        val normal = ProofSession(RewritingEngine.forStage(worlds, later), worlds, later, store = store).also { it.open() }
        normal.dismissIntro()
        normal.hint()
        assertEquals(Messages.HINT_COST, normal.now.message?.text)
    }
}
