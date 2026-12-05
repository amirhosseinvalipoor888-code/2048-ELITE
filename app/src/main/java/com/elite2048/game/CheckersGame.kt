package com.elite2048.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class Draught(val side: Int, val king: Boolean = false)
private data class DraughtMove(val from: Int, val to: Int, val capture: Int = -1)
private data class DraughtState(val board: List<Draught?>, val side: Int)

@Composable
internal fun CheckersGame() {
    var board by remember { mutableStateOf(checkersStart()) }
    var selected by remember { mutableIntStateOf(-1) }
    var turn by remember { mutableIntStateOf(1) }
    var locked by remember { mutableIntStateOf(-1) }
    var vsBot by remember { mutableStateOf(true) }
    var thinking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Your turn — Dark") }
    val moves = remember(board, turn, locked) { checkersLegalMoves(board, turn, locked) }
    val selectedMoves = moves.filter { it.from == selected }
    val winner = remember(board) { checkersWinner(board) }

    fun reset() {
        board = checkersStart(); selected = -1; turn = 1; locked = -1
        thinking = false; message = if (vsBot) "Your turn — Dark" else "Dark moves first"
    }
    fun apply(move: DraughtMove) {
        val next = board.toMutableList()
        val piece = next[move.from] ?: return
        next[move.from] = null
        val crowned = !piece.king && ((piece.side == 1 && move.to / 8 == 7) || (piece.side == 2 && move.to / 8 == 0))
        next[move.to] = if (crowned) piece.copy(king = true) else piece
        if (move.capture >= 0) next[move.capture] = null
        board = next
        val continuation = move.capture >= 0 && !crowned &&
            checkersMoves(next, move.to).any { it.capture >= 0 }
        if (continuation) {
            locked = move.to
            selected = move.to
            message = if (piece.side == 1) "Continue your capture" else "AI is continuing its capture…"
        } else {
            locked = -1; selected = -1; turn = 3 - piece.side
            message = if (turn == 1) "Your turn — Dark" else if (vsBot) "AI is thinking…" else "Light moves"
        }
    }

    LaunchedEffect(board, turn, locked, vsBot, winner) {
        if (vsBot && turn == 2 && winner == 0) {
            thinking = true
            delay(260)
            val options = checkersLegalMoves(board, 2, locked)
            val move = checkersChooseMove(board, options)
            if (move != null) apply(move)
            thinking = false
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text("CHECKERS", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text(when {
            winner == 1 -> "Dark wins!"
            winner == 2 -> if (vsBot) "AI wins!" else "Light wins!"
            thinking -> "AI is thinking…"
            else -> message
        }, color = Color(0xFF9FB6D8), modifier = Modifier.padding(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = vsBot, onClick = { vsBot = true; reset() }, label = { Text("Vs AI") })
            FilterChip(selected = !vsBot, onClick = { vsBot = false; reset() }, label = { Text("2 Players") })
            AssistChip(onClick = { reset() }, label = { Text("New game") })
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF19233A)).padding(5.dp)) {
            for (r in 0..7) Row {
                for (c in 0..7) {
                    val i = r * 8 + c
                    val piece = board[i]
                    val target = selectedMoves.any { it.to == i }
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(1.dp).clip(RoundedCornerShape(5.dp))
                        .background(when { selected == i -> Color(0xFF397E9D); target -> Color(0xFF496C63)
                            (r + c) % 2 == 1 -> Color(0xFF52617B); else -> Color(0xFFE0D9C9) })
                        .clickable(enabled = winner == 0 && !thinking && (!vsBot || turn == 1)) {
                            val chosen = selectedMoves.firstOrNull { it.to == i }
                            if (chosen != null) apply(chosen)
                            else if (piece?.side == turn && (locked == -1 || locked == i)) selected = i
                        }, contentAlignment = Alignment.Center) {
                        if (piece != null) {
                            Box(Modifier.fillMaxSize(.76f).clip(RoundedCornerShape(50))
                                .background(if (piece.side == 1) Color(0xFF252B38) else Color(0xFFF2E8D5)),
                                contentAlignment = Alignment.Center) {
                                if (piece.king) Text("♛", color = if (piece.side == 1) Color(0xFFFFD36B) else Color(0xFF9A6B25), fontSize = 19.sp)
                            }
                        } else if (target) Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha=.8f)))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(if (vsBot) "Offline AI • mandatory captures • multi-jumps • kings" else "Local 2-player • mandatory captures • multi-jumps • kings",
            color = Color(0xFF8293B5), fontSize = 10.sp)
    }
}

private fun checkersStart(): List<Draught?> = List(64) { i ->
    val r = i / 8; val c = i % 8
    if ((r + c) % 2 == 1 && r < 3) Draught(2)
    else if ((r + c) % 2 == 1 && r > 4) Draught(1) else null
}

private fun checkersMoves(board: List<Draught?>, from: Int): List<DraughtMove> {
    val p = board[from] ?: return emptyList()
    val r = from / 8; val c = from % 8
    val dirs = if (p.king) listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        else if (p.side == 1) listOf(1 to -1, 1 to 1) else listOf(-1 to -1, -1 to 1)
    val out = mutableListOf<DraughtMove>()
    for ((dr, dc) in dirs) {
        val nr = r + dr; val nc = c + dc
        if (nr !in 0..7 || nc !in 0..7) continue
        val mid = nr * 8 + nc
        if (board[mid] == null) out.add(DraughtMove(from, mid))
        else if (board[mid]?.side != p.side) {
            val jr = nr + dr; val jc = nc + dc
            if (jr in 0..7 && jc in 0..7 && board[jr * 8 + jc] == null)
                out.add(DraughtMove(from, jr * 8 + jc, mid))
        }
    }
    return out
}

private fun checkersLegalMoves(board: List<Draught?>, side: Int, forcedFrom: Int = -1): List<DraughtMove> {
    val candidates = if (forcedFrom >= 0) checkersMoves(board, forcedFrom)
        else board.indices.filter { board[it]?.side == side }.flatMap { checkersMoves(board, it) }
    val captures = candidates.filter { it.capture >= 0 }
    return if (captures.isNotEmpty()) captures else if (forcedFrom >= 0) emptyList() else candidates
}

private fun checkersApply(board: List<Draught?>, move: DraughtMove): Pair<List<Draught?>, Boolean> {
    val next = board.toMutableList()
    val piece = next[move.from] ?: return board to false
    next[move.from] = null
    val crowned = !piece.king && ((piece.side == 1 && move.to / 8 == 7) || (piece.side == 2 && move.to / 8 == 0))
    next[move.to] = if (crowned) piece.copy(king = true) else piece
    if (move.capture >= 0) next[move.capture] = null
    val more = move.capture >= 0 && !crowned && checkersMoves(next, move.to).any { it.capture >= 0 }
    return next to more
}

private fun checkersWinner(board: List<Draught?>): Int {
    val dark = board.any { it?.side == 1 }
    val light = board.any { it?.side == 2 }
    return when { !dark -> 2; !light -> 1
        checkersLegalMoves(board, 1).isEmpty() -> 2
        checkersLegalMoves(board, 2).isEmpty() -> 1
        else -> 0 }
}

private fun checkersChooseMove(board: List<Draught?>, moves: List<DraughtMove>): DraughtMove? {
    if (moves.isEmpty()) return null
    fun evaluate(b: List<Draught?>): Int = b.indices.sumOf { i ->
        val p = b[i] ?: return@sumOf 0
        val advance = if (p.side == 2) (7 - i / 8) else i / 8
        (if (p.king) 175 else 100) + advance * 3 + if (i / 8 in 2..5 && i % 8 in 2..5) 5 else 0
            .let { if (p.side == 2) it else -it }
    }
    fun search(b: List<Draught?>, side: Int, depth: Int, alphaIn: Int, betaIn: Int): Int {
        val winner = checkersWinner(b)
        if (winner != 0) return if (winner == 2) 10000 + depth else -10000 - depth
        if (depth == 0) return evaluate(b)
        val options = checkersLegalMoves(b, side)
        if (options.isEmpty()) return if (side == 2) -10000 else 10000
        var alpha = alphaIn; var beta = betaIn
        if (side == 2) {
            var best = Int.MIN_VALUE
            for (m in options) {
                val (next, more) = checkersApply(b, m)
                val value = if (more) searchForced(next, side, m.to, depth, alpha, beta)
                    else search(next, 1, depth - 1, alpha, beta)
                best = maxOf(best, value); alpha = maxOf(alpha, best)
                if (alpha >= beta) break
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (m in options) {
                val (next, more) = checkersApply(b, m)
                val value = if (more) searchForced(next, side, m.to, depth, alpha, beta)
                    else search(next, 2, depth - 1, alpha, beta)
                best = minOf(best, value); beta = minOf(beta, best)
                if (alpha >= beta) break
            }
            return best
        }
    }
    fun dummy() = 0
    // Captures are evaluated as complete turns, including every forced jump.
    fun rootScore(move: DraughtMove): Int {
        val (next, more) = checkersApply(board, move)
        return if (more) {
            val continuation = checkersMoves(next, move.to).filter { it.capture >= 0 }
            continuation.maxOfOrNull { cont ->
                val (after, again) = checkersApply(next, cont)
                if (again) evaluate(after) else search(after, 1, 3, Int.MIN_VALUE, Int.MAX_VALUE)
            } ?: evaluate(next)
        } else search(next, 1, 3, Int.MIN_VALUE, Int.MAX_VALUE)
    }
    return moves.maxByOrNull { rootScore(it) }
}
