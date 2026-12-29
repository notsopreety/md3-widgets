package dev.md3.widgets.utility

import dev.md3.widgets.engine.*
import kotlin.random.Random

/*
 * Games that are played on the home screen. A widget only hears taps, so each button already
 * carries the board that follows from it; nothing runs in between.
 */

/** Noughts and crosses. The board is nine letters: x, o or -. */
internal object Noughts {
    private val LINES = listOf(listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8), listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8), listOf(0, 4, 8), listOf(2, 4, 6))
    const val EMPTY = "---------"

    fun read(text: String) = text.takeIf { it.length == 9 && it.all { c -> c in "xo-" } } ?: EMPTY

    fun line(board: String) = LINES.firstOrNull { (a, b, c) -> board[a] != '-' && board[a] == board[b] && board[a] == board[c] }

    fun over(board: String) = line(board) != null || '-' !in board

    fun put(board: String, at: Int, who: Char) = board.replaceRange(at, at + 1, who.toString())

    /** Crosses begin, so whoever has fewer is next. */
    fun turn(board: String) = if (board.count { it == 'x' } > board.count { it == 'o' }) 'o' else 'x'

    private val known = HashMap<String, Int>()

    /** 1 if noughts win from here with the best play of both, -1 if they lose. */
    private fun worth(board: String): Int = synchronized(known) {
        known.getOrPut(board) {
            line(board)?.let { return@getOrPut if (board[it[0]] == 'o') 1 else -1 }
            if ('-' !in board) return@getOrPut 0
            val who = turn(board)
            val next = free(board).map { worth(put(board, it, who)) }
            if (who == 'o') next.max() else next.min()
        }
    }

    private fun free(board: String) = board.indices.filter { board[it] == '-' }

    /** The phone's answer. One that is not [sharp] sees only what lies one move ahead, and not always. */
    fun answer(board: String, sharp: Boolean): String {
        if (over(board)) return board
        val free = free(board)
        val dice = Random(board.hashCode())
        val at = if (sharp) free.shuffled(dice).maxBy { worth(put(board, it, 'o')) } else {
            free.firstOrNull { line(put(board, it, 'o')) != null }
                ?: free.firstOrNull { line(put(board, it, 'x')) != null && dice.nextInt(3) > 0 } ?: free.random(dice)
        }
        return put(board, at, 'o')
    }
}

val TicTacToe = tool(
    "tic_tac_toe", "Tic-tac-toe",
    own = listOf(choice("rival", "Play against", "phone", "phone" to "Phone", "sharp" to "Clever phone", "friend" to "A friend"), hidden("board")),
) {
    card(Rounding.VERY_LARGE)
    val board = Noughts.read(set.text("board")).let { if (it == Noughts.EMPTY && !placed) "x-o-x---o" else it }
    val line = Noughts.line(board)
    val over = Noughts.over(board)
    val cell = 68f
    repeat(9) { i ->
        val x = 14 + (cell + 4) * (i % 3)
        val y = 14 + (cell + 4) * (i / 3)
        val won = line != null && i in line
        fun corner(at: Int) = if (i == at) 24f else JOINED
        corners(x, y, cell, cell, corner(0), corner(2), corner(8), corner(6), if (won) colors.accent else colors.pillBg)
        val mx = x + cell / 2
        val my = y + cell / 2
        val color = if (won) colors.onAccent else if (board[i] == 'x') colors.accent else colors.text
        when (board[i]) {
            'x' -> still(mx, my) {
                line(mx - 16, my - 16, mx + 16, my + 16, 10f, color)
                line(mx + 16, my - 16, mx - 16, my + 16, 10f, color)
            }
            'o' -> ring(mx, my, 18f, 10f, color)
            else -> if (!over) {
                val mine = Noughts.put(board, i, Noughts.turn(board))
                val next = if (set.choice("rival") == "friend") mine else Noughts.answer(mine, set.choice("rival") == "sharp")
                zone(x, y, cell, cell, put("board=$next"), "Row ${i / 3 + 1}, column ${i % 3 + 1}")
            }
        }
    }
    if (!over) return@tool
    val words = when {
        line == null -> "A draw"
        set.choice("rival") == "friend" -> if (board[line[0]] == 'x') "Crosses win" else "Noughts win"
        board[line[0]] == 'x' -> "You win"
        else -> "Phone wins"
    }
    val style = Type(20f, 700, 100, 100)
    val wide = measure(words, style) + 72
    rect(cx - wide / 2, cy - 24, wide, 48f, 24f, colors.pillFill)
    icon(Sym.replay, 22f, colors.onPillFill, cx - wide / 2 + 26, cy)
    text(words, style, colors.onPillFill, cx - wide / 2 + 46, cy, 0f, 0.5f)
    zone(0f, 0f, width, height, put("board=${Noughts.EMPTY}"), "$words. Play again")
}

/** Snake, one step at a tap. Cells count from the top left, the head comes first. */
internal data class Serpent(val cells: List<Int>, val food: Int, val way: Char, val over: Boolean) {
    val score get() = cells.size - 3

    fun write() = "$way.$food.${if (over) 1 else 0}.${cells.joinToString(".")}"

    fun step(to: Char, walls: Boolean): Serpent {
        fun next(way: Char): Int? {
            val x = cells[0] % SIDE + when (way) { 'l' -> -1; 'r' -> 1; else -> 0 }
            val y = cells[0] / SIDE + when (way) { 'u' -> -1; 'd' -> 1; else -> 0 }
            if (walls && (x !in 0 until SIDE || y !in 0 until SIDE)) return null
            return y.mod(SIDE) * SIDE + x.mod(SIDE)
        }
        // It cannot turn on the spot; then it just goes on.
        val turn = if (next(to) == cells[1]) way else to
        val head = next(turn) ?: return copy(way = turn, over = true)
        val eats = head == food
        val body = if (eats) cells else cells.dropLast(1)
        if (head in body) return copy(way = turn, over = true)
        val all = listOf(head) + body
        val free = (0 until SIDE * SIDE) - all.toSet()
        return Serpent(all, if (!eats) food else free.randomOrNull() ?: -1, turn, free.isEmpty())
    }

    companion object {
        const val SIDE = 9
        val START = Serpent(listOf(39, 38, 37), 42, 'r', false)

        fun read(text: String): Serpent? {
            val parts = text.split('.')
            val way = parts[0].singleOrNull()?.takeIf { it in "lrud" } ?: return null
            val numbers = parts.drop(1).map { it.toIntOrNull() ?: return null }
            if (numbers.size < 5 || numbers.drop(2).any { it !in 0 until SIDE * SIDE }) return null
            return Serpent(numbers.drop(2), numbers[0], way, numbers[1] == 1)
        }
    }
}

val Snake = tool("snake", "Snake", 492f, own = listOf(toggle("walls", "Walls around the field", false), hidden("snake"), hidden("best"))) {
    card(Rounding.VERY_LARGE)
    val game = Serpent.read(set.text("snake")) ?: Serpent.START
    val side = 212f
    val cell = side / Serpent.SIDE
    rect(14f, 14f, side, side, Rounding.LARGE, colors.pillBg)
    fun middle(at: Int) = 14 + cell * (at % Serpent.SIDE + 0.5f) to 14 + cell * (at / Serpent.SIDE + 0.5f)
    if (set.bool("walls")) border(14f, 14f, side, side, Rounding.LARGE, 4f, colors.subtext)
    if (game.food >= 0) middle(game.food).let { (x, y) -> shape("Flower", x - 11, y - 11, 22f, colors.warning) }
    game.cells.forEachIndexed { i, at ->
        val (x, y) = middle(at)
        if (i == 0) shape("Cookie4Sided", x - 13, y - 13, 26f, if (game.over) colors.subtext else colors.accent)
        else circle(x, y, 9.5f, (if (game.over) colors.subtext else colors.accent).alpha(1 - 0.5f * i / game.cells.size))
    }
    val best = maxOf(set.text("best").toIntOrNull() ?: 0, game.score)
    text("${game.score}", Type(34f, 780, 90, 100), colors.text, 246f, 12f)
    text("Best $best", Type(16f, 550, 100, 100), colors.subtext, 474f, 24f, 1f)
    if (game.over) {
        text("Game over", Type(26f, 700, 100, 100), colors.text, 360f, 92f, 0.5f)
        button(280f, 136f, 160f, 56f, Sym.replay, "Again", colors.accent, colors.onAccent, put("snake=${Serpent.START.write()};best=$best"))
        return@tool
    }
    fun arrow(way: Char, x: Float, y: Float, symbol: Char, label: String) {
        val strong = way == game.way
        button(
            x, y, 72f, 76f, symbol, "", if (strong) colors.accent else colors.pillFill, if (strong) colors.onAccent else colors.onPillFill,
            put("snake=${game.step(way, set.bool("walls")).write()};best=$best"), label, 32f, left = if (strong) 36f else 22f,
        )
    }
    arrow('u', 324f, 64f, Sym.arrow_upward, "Up")
    arrow('l', 246f, 146f, Sym.arrow_back, "Left")
    arrow('d', 324f, 146f, Sym.arrow_downward, "Down")
    arrow('r', 402f, 146f, Sym.arrow_forward, "Right")
}
