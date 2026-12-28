package org.comseung.mylean.core.game

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import org.comseung.mylean.core.model.Worlds
import org.comseung.mylean.core.model.expr.Expr
import org.comseung.mylean.core.model.expr.write
import org.comseung.mylean.engine.api.ExprNode
import org.comseung.mylean.engine.fake.ScriptedEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 진짜 Lean 서버가 녹화에 남긴 모든 목표와 가정의 식을 두 표기로 적어 본다.
 * 칠판은 서버가 보낸 트리를 그리기만 하므로, 그 트리로 Lean 의 글을 그대로 다시 쓸 수 있어야 하고
 * 어느 표기에서든 모든 하위 식이 자리를 가져야 한다(그래야 바뀔 자리를 칠하고 고를 자리를 탭할 수 있다).
 */
class BoardRecordingsTest {

    private val worlds: Worlds = Worlds.decode(
        File(System.getProperty("garden.worlds") ?: error("garden.worlds 가 설정되지 않음")).readText(),
    )
    private val json = Json { ignoreUnknownKeys = true }

    /** 녹화에 나온 (식의 글, 트리) 전부. 목표는 `target`, 가정은 `type` 옆에 `tree` 가 있다. */
    private fun recorded(): Set<Pair<String, ExprNode>> {
        val out = LinkedHashSet<Pair<String, ExprNode>>()
        fun visit(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    val tree = e["tree"] as? JsonObject
                    val text = (e["target"] ?: e["type"] ?: e["body"]) as? JsonPrimitive
                    if (tree != null && text != null) out.add(text.content to json.decodeFromJsonElement<ExprNode>(tree))
                    e.values.forEach(::visit)
                }
                is JsonArray -> e.forEach(::visit)
                else -> Unit
            }
        }
        for (script in ScriptedEngine.loadStageRecordings(worlds.stages.map { it.id })) {
            for ((_, response) in script.exchanges) visit(response)
        }
        return out
    }

    private fun paths(e: Expr, at: List<Int> = emptyList()): List<List<Int>> =
        listOf(at) + ((e as? Expr.App)?.args.orEmpty().flatMapIndexed { i, arg -> paths(arg, at + i) })

    private fun nodes(n: ExprNode): List<ExprNode> = listOf(n) + n.args.orEmpty().flatMap(::nodes)

    @Test
    fun everyRecordedExpressionIsWrittenFromItsTreeInBothNotations() {
        val all = recorded()
        assertTrue("녹화에서 식을 찾지 못함", all.size > 500)
        for ((text, tree) in all) {
            // 서버 트리만으로 Lean 의 글을 그대로 다시 쓴다. 문자열을 읽지 않는다.
            val expr = Board.fromTree(tree)
            assertNotNull("모르는 마디: $text", expr)
            val plain = expr!!.write(pretty = false)
            assertEquals(text, plain.text)
            assertEquals(expr, Board.expr(text, tree))
            // 트리의 길은 서버의 path 와 같고, 그 자리의 글은 서버가 준 그 하위 식의 글이다.
            for (node in nodes(tree)) {
                val at = plain.range(node.path)
                assertNotNull("$text 의 ${node.path}", at)
                assertEquals("$text 의 ${node.path}", node.str, text.substring(at!!))
            }
            // 예쁜 표기에서도 모든 하위 식이 비지 않은 자리를 갖는다. 올린 곳은 글 안에 있고 서로 겹치지 않는다.
            val pretty = expr.write(pretty = true)
            for (path in paths(expr)) {
                val at = pretty.range(path)
                assertTrue("$text 의 $path (${pretty.text})", at != null && !at.isEmpty() && at.last < pretty.text.length)
            }
            var end = 0
            for (r in pretty.raised) {
                assertTrue("$text (${pretty.text})", r.start >= end && r.end > r.start && r.end <= pretty.text.length && r.level >= 1)
                end = r.end
            }
            assertEquals(text, '^' in text, pretty.raised.isNotEmpty())
            assertTrue(text, '^' !in pretty.text && '*' !in pretty.text)
            // 곱과 그 인자가 함께 고를 자리여도, 가운뎃점을 넣으면 곱에는 인자가 덮지 않는 글자가 생긴다.
            val products = paths(expr).filter { p -> p.fold(expr as Expr) { e, i -> (e as Expr.App).args[i] }.let { it is Expr.App && it.op == "*" } }
            val dotted = expr.write(pretty = true, dots = products.toSet())
            for (p in products) {
                val whole = dotted.range(p)!!
                val covered = dotted.range(p + 0)!!.count() + dotted.range(p + 1)!!.count()
                assertTrue("$text 의 $p (${dotted.text})", whole.count() > covered)
            }
        }
    }
}
