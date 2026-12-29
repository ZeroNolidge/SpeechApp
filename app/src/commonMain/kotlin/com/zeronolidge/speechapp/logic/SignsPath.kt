package com.zeronolidge.speechapp.logic

/**
 * Rory's Signs (logic game B): if-then rules shown as pictures. Every answer is a walk.
 * 1 yes or no: walk to the blue check (yes) or the orange X (no).
 * 2 one rule: the arrow that leaves the blue stone must be the rule's arrow.
 * 3 two outcomes: blue and red stones, each with its own arrow.
 * 4 NOT: "if it's NOT blue, go <arrow>". The yellow stone must follow it; the blue stone is
 *   free choice (Ruby): any next arrow counts there.
 */
enum class SignsRung(val title: String) {
    YES_NO("Yes or no"),
    ONE_RULE("One rule"),
    TWO_RULES("Two outcomes"),
    NOT("Not"),
}

enum class SignColor { BLUE, RED, YELLOW }

/** A solid colored rule stone. [free] marks the blue stone on the NOT rung: any next arrow counts. */
data class RuleStone(val cell: Cell, val color: SignColor, val free: Boolean = false)

/** One picture rule: [color] (with a slash when [negated]) then [arrow]. */
data class SignRule(val color: SignColor, val arrow: Cmd, val negated: Boolean = false)

data class SignsPuzzle(
    val rung: SignsRung,
    val variant: Int,
    val rows: Int,
    val cols: Int,
    val stones: Set<Cell>,
    val start: Cell,
    /** Rungs 2-4: the flower Rory walks to. */
    val goal: Cell? = null,
    val ruleStones: List<RuleStone> = emptyList(),
    val rules: List<SignRule> = emptyList(),
    /** Rung 1: the stone Rory asks about, and the check / X stones. */
    val asked: Cell? = null,
    val askedColor: SignColor = SignColor.BLUE,
    val yes: Cell? = null,
    val no: Cell? = null,
    val spoken: String,
) {
    fun ruleStoneAt(c: Cell): RuleStone? = ruleStones.firstOrNull { it.cell == c }
    /** Rung 1: is the answer yes? */
    val answerYes: Boolean get() = askedColor == SignColor.BLUE
}

enum class SignsStopWhy { RULE, WRONG_ANSWER, SHORT, BUMP, MISSED_SIGNS }

sealed interface SignsOutcome {
    val path: List<Cell>
    data class Won(override val path: List<Cell>) : SignsOutcome
    /** [rule] is the rule that was broken (RULE) so Rory can name it again. */
    data class Stopped(override val path: List<Cell>, val why: SignsStopWhy, val rule: SignRule? = null) : SignsOutcome
}

object SignsPath {
    const val TITLE = "Rory's Signs"
    const val SPOKEN_TITLE = "Rory's Signs!"
    const val WRONG_ANSWER_LINE = "Look at the stone again! Is it blue?"
    const val SHORT_LINE = "I need a few more steps!"
    const val MISSED_BLUE_RED_LINE = "I need to step on the blue stone and the red stone!"
    const val MISSED_BLUE_YELLOW_LINE = "I need to step on the blue stone and the yellow stone!"
    const val DEMO_HANDOFF = "Your turn! Get me to the flower!"

    fun missedSignsLine(p: SignsPuzzle): String =
        if (p.ruleStones.any { it.color == SignColor.YELLOW }) MISSED_BLUE_YELLOW_LINE else MISSED_BLUE_RED_LINE

    fun demoLine(rung: SignsRung): String? = when (rung) {
        SignsRung.ONE_RULE -> "Watch me! When I'm on the blue stone, I go up next!"
        SignsRung.TWO_RULES -> "Watch me! When I'm on the red stone, I go down next! When I'm on the blue stone, I go up next!"
        SignsRung.NOT -> "Watch me! This means NOT blue. When I'm on the yellow stone, that's NOT blue, so I go right! Blue stones, you pick my next step!"
        SignsRung.YES_NO -> null
    }
    const val YES_LINE = "Yes, it's blue! You checked the stone!"
    const val NO_LINE = "No, it's not blue! You checked the stone!"
    val WIN_LINES = listOf("You checked the sign!", "You planned it!", "You thought it through!")

    val arrows = listOf(Cmd.UP, Cmd.DOWN, Cmd.LEFT, Cmd.RIGHT)
    private fun dir(cmd: Cmd) = PathLadder.dir(cmd)
    private fun c(r: Int, col: Int) = Cell(r, col)

    fun word(cmd: Cmd): String = when (cmd) {
        Cmd.UP -> "up"
        Cmd.DOWN -> "down"
        Cmd.LEFT -> "left"
        else -> "right"
    }

    fun colorWord(c: SignColor) = c.name.lowercase()

    /** The rule that applies when Rory stands on [at] and is about to leave, or null if any arrow is fine. */
    fun ruleLeaving(p: SignsPuzzle, at: Cell): SignRule? {
        val rs = p.ruleStoneAt(at) ?: return null
        if (rs.free) return null
        return when (p.rung) {
            SignsRung.ONE_RULE, SignsRung.TWO_RULES -> p.rules.firstOrNull { !it.negated && it.color == rs.color }
            SignsRung.NOT -> p.rules.firstOrNull { it.negated && it.color != rs.color }
            SignsRung.YES_NO -> null
        }
    }

    fun run(p: SignsPuzzle, plan: List<Cmd>): SignsOutcome {
        val path = mutableListOf(p.start)
        var pos = p.start
        for (cmd in plan) {
            val rule = ruleLeaving(p, pos)
            if (rule != null && rule.arrow != cmd) return SignsOutcome.Stopped(path, SignsStopWhy.RULE, rule)
            val to = pos.step(dir(cmd))
            if (to !in p.stones) return SignsOutcome.Stopped(path, SignsStopWhy.BUMP)
            pos = to
            path += pos
            if (p.rung != SignsRung.YES_NO && pos == p.goal) {
                if (missedSigns(p, path)) return SignsOutcome.Stopped(path, SignsStopWhy.MISSED_SIGNS)
                return SignsOutcome.Won(path)
            }
        }
        if (p.rung == SignsRung.YES_NO) {
            return when (pos) {
                p.yes -> if (p.answerYes) SignsOutcome.Won(path) else SignsOutcome.Stopped(path, SignsStopWhy.WRONG_ANSWER)
                p.no -> if (!p.answerYes) SignsOutcome.Won(path) else SignsOutcome.Stopped(path, SignsStopWhy.WRONG_ANSWER)
                else -> SignsOutcome.Stopped(path, SignsStopWhy.SHORT)
            }
        }
        // Stopped on a rule stone without taking its next arrow: name the rule.
        val waiting = ruleLeaving(p, pos)
        if (waiting != null) return SignsOutcome.Stopped(path, SignsStopWhy.RULE, waiting)
        return SignsOutcome.Stopped(path, SignsStopWhy.SHORT)
    }

    /** Rungs 3 and 4: the goal only counts once every rule stone (both colors) has been visited. */
    fun missedSigns(p: SignsPuzzle, path: List<Cell>): Boolean =
        (p.rung == SignsRung.TWO_RULES || p.rung == SignsRung.NOT) && p.ruleStones.any { it.cell !in path }

    /** Shortest plan that wins while obeying every rule (breadth first). */
    fun solve(p: SignsPuzzle, from: Cell = p.start): List<Cmd>? {
        val need = p.ruleStones.map { it.cell }
        fun maskOf(c: Cell, m: Int): Int { val i = need.indexOf(c); return if (i < 0) m else m or (1 shl i) }
        val full = (1 shl need.size) - 1
        val both = p.rung == SignsRung.TWO_RULES || p.rung == SignsRung.NOT
        data class N(val c: Cell, val m: Int)
        val startN = N(from, maskOf(from, 0))
        val prev = HashMap<N, Pair<N, Cmd>?>()
        prev[startN] = null
        var frontier = listOf(startN)
        fun goal(n: N) = if (p.rung == SignsRung.YES_NO) n.c == (if (p.answerYes) p.yes else p.no) else n.c == p.goal && (!both || n.m == full)
        while (frontier.isNotEmpty()) {
            val next = mutableListOf<N>()
            for (n in frontier) {
                if (goal(n) && (n.c != from || p.rung == SignsRung.YES_NO)) {
                    val out = mutableListOf<Cmd>()
                    var k: N? = n
                    while (k != null) {
                        val pr = prev[k] ?: break
                        out += pr.second
                        k = pr.first
                    }
                    return out.reversed()
                }
                val rule = ruleLeaving(p, n.c)
                for (a in arrows) {
                    if (rule != null && rule.arrow != a) continue
                    val to = n.c.step(dir(a))
                    if (to !in p.stones) continue
                    // Reaching the goal without both sign stones stops the walk there.
                    if (both && to == p.goal && maskOf(to, n.m) != full) continue
                    val nn = N(to, maskOf(to, n.m))
                    if (nn !in prev) {
                        prev[nn] = n to a
                        next += nn
                    }
                }
            }
            frontier = next
        }
        return null
    }

    /** Every stone that lies on at least one winning route (routes that obey every rule). */
    fun stonesOnSomeSolution(p: SignsPuzzle): Set<Cell> {
        val found = mutableSetOf<Cell>()
        val limit = 9
        fun wins(path: List<Cell>): Boolean {
            val end = path.last()
            if (p.rung == SignsRung.YES_NO) return end == (if (p.answerYes) p.yes else p.no)
            return end == p.goal && !missedSigns(p, path)
        }
        fun walk(path: List<Cell>) {
            val here = path.last()
            if (path.size > 1 && wins(path)) { found += path; return }
            if (path.size > limit) return
            val rule = ruleLeaving(p, here)
            for (a in arrows) {
                if (rule != null && rule.arrow != a) continue
                val to = here.step(dir(a))
                if (to in p.stones && (to !in path || to == p.goal)) walk(path + to)
            }
        }
        walk(listOf(p.start))
        return found
    }

    fun isRealAttempt(p: SignsPuzzle, plan: List<Cmd>, outcome: SignsOutcome.Stopped): Boolean {
        if (plan.isEmpty()) return false
        if (outcome.why == SignsStopWhy.SHORT && plan.size < 2) return false
        if (outcome.why == SignsStopWhy.BUMP && plan.size < 2) return false
        return true
    }

    /** NOT rung: said when Rory lands on the free-choice stone (the color named in the NOT rule). */
    fun freeLine(c: SignColor) = "It's ${colorWord(c)}, so the rule doesn't count. You pick my next step!"

    fun ruleLine(r: SignRule): String =
        if (r.negated) "When I'm on the yellow stone, that's NOT ${colorWord(r.color)}, so I go ${word(r.arrow)} next!"
        else "When I'm on the ${colorWord(r.color)} stone, I go ${word(r.arrow)} next!"

    private fun all(rows: Int, cols: Int) = (0 until rows).flatMap { r -> (0 until cols).map { c(r, it) } }.toSet()

    fun puzzle(rung: SignsRung, n: Int = 0): SignsPuzzle {
        val v = ((n % 4) + 4) % 4
        return when (rung) {
            SignsRung.YES_NO -> yesNo(v)
            SignsRung.ONE_RULE -> oneRule(v)
            SignsRung.TWO_RULES -> twoRules(v)
            SignsRung.NOT -> notRule(v)
        }
    }

    // Rung 1: 3x4. Rory asks about the stone beside him.
    private fun yesNo(v: Int): SignsPuzzle {
        val stones = all(3, 4) - c(0, 0) - c(2, 0)
        val asked = c(1, 1)
        val (color, yes, no) = when (v) {
            0 -> Triple(SignColor.BLUE, c(0, 2), c(2, 2))
            1 -> Triple(SignColor.RED, c(0, 3), c(2, 3))
            2 -> Triple(SignColor.YELLOW, c(0, 2), c(2, 3))
            else -> Triple(SignColor.BLUE, c(2, 2), c(0, 2))
        }
        return SignsPuzzle(
            SignsRung.YES_NO, v, 3, 4, stones + c(0, 0) - c(0, 0), c(1, 0),
            asked = asked, askedColor = color, yes = yes, no = no,
            spoken = "Is this stone blue? Walk to the check for yes, or the X for no!",
        )
    }

    private fun oneRule(v: Int): SignsPuzzle {
        val start = c(1, 0)
        val blue = c(1, 1)
        return when (v) {
            0 -> SignsPuzzle(SignsRung.ONE_RULE, v, 3, 4,
                setOf(start, blue, c(0, 1), c(0, 2), c(0, 3), c(2, 1), c(1, 2)), start,
                goal = c(0, 3), ruleStones = listOf(RuleStone(blue, SignColor.BLUE)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.UP)),
                spoken = "When I'm on the blue stone, I go up next! Get me to the flower!")
            1 -> SignsPuzzle(SignsRung.ONE_RULE, v, 3, 4,
                setOf(start, blue, c(2, 1), c(2, 2), c(2, 3), c(0, 1), c(1, 2)), start,
                goal = c(2, 3), ruleStones = listOf(RuleStone(blue, SignColor.BLUE)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.DOWN)),
                spoken = "When I'm on the blue stone, I go down next! Get me to the flower!")
            2 -> SignsPuzzle(SignsRung.ONE_RULE, v, 3, 4,
                setOf(start, blue, c(1, 2), c(1, 3), c(0, 1), c(2, 1), c(0, 2)), start,
                goal = c(1, 3), ruleStones = listOf(RuleStone(blue, SignColor.BLUE)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.RIGHT)),
                spoken = "When I'm on the blue stone, I go right next! Get me to the flower!")
            else -> SignsPuzzle(SignsRung.ONE_RULE, v, 3, 4,
                setOf(c(1, 3), c(1, 2), c(1, 1), c(1, 0), c(0, 2), c(2, 2), c(0, 1)), c(1, 3),
                goal = c(1, 0), ruleStones = listOf(RuleStone(c(1, 2), SignColor.BLUE)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.LEFT)),
                spoken = "When I'm on the blue stone, I go left next! Get me to the flower!")
        }
    }

    private fun twoRules(v: Int): SignsPuzzle {
        val start = c(1, 0)
        // Red first, then blue, or the other way round.
        return when (v) {
            0 -> SignsPuzzle(SignsRung.TWO_RULES, v, 3, 4,
                setOf(start, c(1, 1), c(2, 1), c(2, 2), c(1, 2), c(1, 3), c(0, 1), c(2, 3)), start,
                goal = c(1, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.RED), RuleStone(c(2, 2), SignColor.BLUE)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.UP), SignRule(SignColor.RED, Cmd.DOWN)),
                spoken = "When I'm on the blue stone, I go up next! When I'm on the red stone, I go down next! Get me to the flower!")
            1 -> SignsPuzzle(SignsRung.TWO_RULES, v, 3, 4,
                setOf(start, c(1, 1), c(0, 1), c(0, 2), c(1, 2), c(1, 3), c(2, 1), c(0, 3)), start,
                goal = c(1, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.BLUE), RuleStone(c(0, 2), SignColor.RED)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.UP), SignRule(SignColor.RED, Cmd.DOWN)),
                spoken = "When I'm on the blue stone, I go up next! When I'm on the red stone, I go down next! Get me to the flower!")
            2 -> SignsPuzzle(SignsRung.TWO_RULES, v, 3, 4,
                setOf(start, c(1, 1), c(1, 2), c(0, 2), c(0, 3), c(2, 1), c(2, 2), c(1, 3)), start,
                goal = c(0, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.RED), RuleStone(c(1, 2), SignColor.BLUE)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.UP), SignRule(SignColor.RED, Cmd.RIGHT)),
                spoken = "When I'm on the blue stone, I go up next! When I'm on the red stone, I go right next! Get me to the flower!")
            else -> SignsPuzzle(SignsRung.TWO_RULES, v, 3, 4,
                setOf(start, c(1, 1), c(2, 1), c(2, 2), c(2, 3), c(0, 1), c(1, 2), c(1, 3)), start,
                goal = c(2, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.BLUE), RuleStone(c(2, 2), SignColor.RED)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.DOWN), SignRule(SignColor.RED, Cmd.RIGHT)),
                spoken = "When I'm on the blue stone, I go down next! When I'm on the red stone, I go right next! Get me to the flower!")
        }
    }

    private fun notRule(v: Int): SignsPuzzle {
        val start = c(1, 0)
        return when (v) {
            0 -> SignsPuzzle(SignsRung.NOT, v, 3, 4,
                setOf(start, c(1, 1), c(1, 2), c(1, 3), c(0, 1), c(2, 1), c(0, 2), c(2, 2)), start,
                goal = c(1, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.YELLOW), RuleStone(c(1, 2), SignColor.BLUE, free = true)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.RIGHT, negated = true)),
                spoken = "When I'm on the yellow stone, that's NOT blue, so I go right next! Get me to the flower!")
            1 -> SignsPuzzle(SignsRung.NOT, v, 3, 4,
                setOf(start, c(1, 1), c(1, 2), c(0, 2), c(0, 3), c(2, 2), c(0, 1), c(2, 1)), start,
                goal = c(0, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.BLUE, free = true), RuleStone(c(1, 2), SignColor.YELLOW)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.UP, negated = true)),
                spoken = "When I'm on the yellow stone, that's NOT blue, so I go up next! Get me to the flower!")
            2 -> SignsPuzzle(SignsRung.NOT, v, 3, 4,
                setOf(start, c(1, 1), c(1, 2), c(2, 2), c(2, 3), c(0, 2), c(0, 1), c(2, 1)), start,
                goal = c(2, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.YELLOW), RuleStone(c(1, 2), SignColor.BLUE, free = true)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.RIGHT, negated = true)),
                spoken = "When I'm on the yellow stone, that's NOT blue, so I go right next! Get me to the flower!")
            else -> SignsPuzzle(SignsRung.NOT, v, 3, 4,
                setOf(start, c(1, 1), c(1, 2), c(1, 3), c(2, 3), c(0, 1), c(2, 1), c(0, 2)), start,
                goal = c(2, 3),
                ruleStones = listOf(RuleStone(c(1, 1), SignColor.BLUE, free = true), RuleStone(c(1, 2), SignColor.YELLOW)),
                rules = listOf(SignRule(SignColor.BLUE, Cmd.RIGHT, negated = true)),
                spoken = "When I'm on the yellow stone, that's NOT blue, so I go right next! Get me to the flower!")
        }
    }
}
