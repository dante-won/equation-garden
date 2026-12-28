package org.comseung.mylean.core.model.tactic

/**
 * 커맨드 라인에서 친 한 줄을 [TacticCommand] 로 복원한다.
 *
 * 화면에 카드로 보여 주기 위한 것이고 Lean 의 문법 검사를 대신하지 않는다.
 * 읽지 못한 줄은 [TacticCommand.Raw] 가 되어 그대로 Lean 에 간다. 파서가 틀려도 판정에는 영향이 없다.
 */
object TacticParser {

    /** [hyps] 는 지금 화면에 있는 가정 이름. 인자 없는 이름이 여기에 있으면 카드가 아니라 가정으로 읽는다. */
    fun parse(line: String, hyps: Set<String> = emptySet()): TacticCommand {
        val text = line.trim().replace("<-", "←")
        return structured(text, hyps) ?: TacticCommand.Raw(line.trim())
    }

    private fun structured(text: String, hyps: Set<String>): TacticCommand? {
        when (text) {
            "rfl" -> return TacticCommand.Rfl
            "intro" -> return TacticCommand.Intro()
            "left" -> return TacticCommand.Left
            "right" -> return TacticCommand.Right
            "contradiction" -> return TacticCommand.Contradiction
            "constructor" -> return TacticCommand.Constructor
        }
        val (head, rest) = splitHead(text) ?: return null
        return when (head) {
            "rw" -> rw(rest, hyps, occurrence = null)
            "nth_rw" -> {
                val (n, tail) = splitHead(rest) ?: return null
                val occurrence = n.toIntOrNull()?.takeIf { it >= 1 } ?: return null
                rw(tail, hyps, occurrence)
            }
            "induction" -> ident(rest)?.let { TacticCommand.Induction(it) }
            "cases" -> ident(rest)?.let { TacticCommand.Cases(it) }
            "exact" -> term(rest, hyps)?.let { TacticCommand.Exact(it) }
            "apply" -> apply(rest, hyps)
            "intro" -> {
                val names = rest.split(WHITESPACE)
                if (names.all { IDENT.matches(it) }) TacticCommand.Intro(names) else null
            }
            "use" -> TacticCommand.Use(rest)
            "obtain" -> obtain(rest)
            "have" -> have(rest)
            "set" -> set(rest)
            "simp" -> {
                val (only, list) = splitHead(rest) ?: return null
                if (only != "only") return null
                val names = bracketItems(list) ?: return null
                if (names.all { IDENT.matches(it) }) TacticCommand.Tidy(names) else null
            }
            else -> null
        }
    }

    /** `[규칙, …]` 뒤에 `at h` 가 올 수 있다. `rw[...]` 처럼 붙여 써도 받는다. */
    private fun rw(rest: String, hyps: Set<String>, occurrence: Int?): TacticCommand? {
        if (!rest.startsWith("[")) return null
        val close = rest.indexOf(']')
        if (close < 0) return null
        val items = splitTopLevel(rest.substring(1, close), ',')
        if (items.isEmpty()) return null
        val rules = items.map { rule(it, hyps) ?: return null }
        val tail = rest.substring(close + 1).trim()
        val at = when {
            tail.isEmpty() -> Location.Goal
            else -> {
                val (word, name) = splitHead(tail) ?: return null
                if (word != "at" || !IDENT.matches(name)) return null
                Location.Hyp(name)
            }
        }
        return TacticCommand.Rw(rules, at, occurrence)
    }

    /** `apply c` 또는 `apply c at h`. ↔ 의 한쪽 화살표는 `apply c.mp`, `apply c.mpr`. */
    private fun apply(rest: String, hyps: Set<String>): TacticCommand? {
        val m = APPLY_AT.matchEntire(rest)
        val at = if (m == null) Location.Goal else m.groupValues[2].takeIf { IDENT.matches(it) }?.let { Location.Hyp(it) } ?: return null
        val text = m?.groupValues?.get(1) ?: rest
        val split = sideOf(text.trim())
        if (split != null) {
            val (base, side) = split
            val term = term(base, hyps) ?: return null
            return TacticCommand.Apply(term, at, side)
        }
        return term(text, hyps)?.let { TacticCommand.Apply(it, at) }
    }

    /** `c.mp` 와 `c.mpr` 에서 `c` 와 화살표를 뗀다. 인자를 붙인 꼴은 `(c a b).mp` 다. 아니면 null. */
    private fun sideOf(text: String): Pair<String, IffSide>? {
        val side = IffSide.entries.firstOrNull { text.endsWith("." + it.field) } ?: return null
        val base = text.dropLast(side.field.length + 1)
        return when {
            isParenthesized(base) -> base.substring(1, base.length - 1).trim() to side
            IDENT.matches(base) -> base to side
            else -> null
        }
    }

    private fun rule(text: String, hyps: Set<String>): RwRule? {
        val t = text.trim()
        val reverse = t.startsWith("←")
        val term = term(if (reverse) t.substring(1) else t, hyps) ?: return null
        return RwRule(term, reverse)
    }

    /** 이름 하나와 그 뒤의 인자들. 인자는 변수·숫자이거나 괄호로 묶은 식이다. */
    private fun term(text: String, hyps: Set<String>): TermRef? {
        val parts = splitTopLevel(text.trim(), ' ')
        val name = parts.firstOrNull() ?: return null
        if (!IDENT.matches(name)) return null
        val args = parts.drop(1).map { arg ->
            when {
                isParenthesized(arg) -> arg.substring(1, arg.length - 1).trim()
                ATOM.matches(arg) -> arg
                else -> return null
            }
        }
        return if (args.isEmpty() && name in hyps) TermRef.Hyp(name) else TermRef.Card(name, args)
    }

    /** 게임의 `have h := c x y …`. 형을 적은 꼴(`have h : P := …`)은 읽지 않는다. 서버도 받지 않는다. */
    private fun have(rest: String): TacticCommand? {
        val m = HAVE.matchEntire(rest) ?: return null
        val name = m.groupValues[1]
        if (!IDENT.matches(name)) return null
        val term = term(m.groupValues[2], emptySet()) as? TermRef.Card ?: return null
        return TacticCommand.Have(name, term.name, term.args)
    }

    /** 게임의 `set c := 식`. 식은 읽지 않고 그대로 둔다: 칠판에 있는 식인지는 서버가 본다. */
    private fun set(rest: String): TacticCommand? {
        val m = HAVE.matchEntire(rest) ?: return null
        val name = m.groupValues[1]
        if (!IDENT.matches(name)) return null
        return TacticCommand.Set(name, m.groupValues[2].trim())
    }

    private fun obtain(rest: String): TacticCommand? {
        // 게임의 `obtain h`: 가정 하나. 새 수와 식의 이름은 서버가 붙인다.
        ident(rest)?.let { return TacticCommand.Obtain(emptyList(), it) }
        val m = OBTAIN.matchEntire(rest) ?: return null
        val pattern = m.groupValues[1].split(',').map { it.trim() }
        if (pattern.any { !IDENT.matches(it) }) return null
        return TacticCommand.Obtain(pattern, m.groupValues[2])
    }

    private fun ident(text: String): String? = text.trim().takeIf { IDENT.matches(it) }

    /** 첫 낱말과 나머지. 나머지가 없으면 null. `rw[x]` 는 `rw` 와 `[x]` 로 가른다. */
    private fun splitHead(text: String): Pair<String, String>? {
        val end = text.indexOfFirst { it.isWhitespace() || it == '[' }
        if (end <= 0) return null
        val rest = text.substring(end).trim()
        return if (rest.isEmpty()) null else text.substring(0, end) to rest
    }

    private fun bracketItems(text: String): List<String>? {
        if (!text.startsWith("[") || !text.endsWith("]")) return null
        return splitTopLevel(text.substring(1, text.length - 1), ',').takeIf { it.isNotEmpty() }
    }

    /** 괄호 밖의 [separator] 에서만 자른다. 빈 조각은 버린다. 괄호 짝이 맞지 않으면 빈 목록. */
    private fun splitTopLevel(text: String, separator: Char): List<String> {
        val out = ArrayList<String>()
        val current = StringBuilder()
        var depth = 0
        for (c in text) {
            if (c == '(') depth++
            if (c == ')') depth--
            if (depth < 0) return emptyList()
            val isSeparator = if (separator == ' ') c.isWhitespace() else c == separator
            if (isSeparator && depth == 0) {
                if (current.isNotBlank()) out.add(current.toString().trim())
                current.clear()
            } else {
                current.append(c)
            }
        }
        if (depth != 0) return emptyList()
        if (current.isNotBlank()) out.add(current.toString().trim())
        return out
    }

    private val WHITESPACE = Regex("\\s+")

    /** Lean 이름. 한글 이름과 `MyNat.add_zero`, `Garden.Custom.«내_덧셈_마법»` 꼴을 받는다. */
    private val IDENT = Regex("[\\p{L}_«][\\p{L}\\p{Nd}\\p{Nl}\\p{No}_.'«»!?]*")
    /** 변수나 숫자 하나. 뒤에 `⁻¹` 가 붙을 수 있다(`a⁻¹`). */
    private val ATOM = Regex("[\\p{L}\\p{Nd}\\p{Nl}\\p{No}_.'«»]+(⁻¹)*")
    private val APPLY_AT = Regex("(.+?)\\s+at\\s+(\\S+)")
    private val HAVE = Regex("(\\S+)\\s*:=\\s*(.+)")
    private val OBTAIN = Regex("⟨([^⟩]+)⟩\\s*:=\\s*(\\S+)")
}
