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

private data class Draught(val side: Int, val king: Boolean = false)

@Composable
internal fun CheckersGame() {
    var board by remember { mutableStateOf(checkersStart()) }
    var selected by remember { mutableIntStateOf(-1) }
    var turn by remember { mutableIntStateOf(1) }
    var message by remember { mutableStateOf("Dark moves first") }
    val captures = remember(board, turn) { checkersCaptures(board, turn) }
    val legal = remember(board, turn, selected) {
        if (selected < 0) emptyList() else checkersMoves(board, selected).filter { captures.isEmpty() || it.capture >= 0 }
    }
    fun reset() { board = checkersStart(); selected = -1; turn = 1; message = "Dark moves first" }
    fun move(to: Int) {
        val option = legal.firstOrNull { it.to == to } ?: return
        val next = board.toMutableList()
        val piece = next[selected] ?: return
        next[selected] = null
        next[to] = if (!piece.king && ((piece.side == 1 && to / 8 == 7) || (piece.side == 2 && to / 8 == 0))) piece.copy(king = true) else piece
        if (option.capture >= 0) next[option.capture] = null
        board = next
        val more = option.capture >= 0 && checkersMoves(next, to).any { it.capture >= 0 }
        if (!more) turn = 3 - turn
        selected = if (more) to else -1
        val remaining = next.count { it?.side == 3 - turn }
        message = when { remaining == 0 -> if (turn == 1) "Light wins!" else "Dark wins!"; more -> "Continue your capture"; else -> if (turn == 1) "Dark to move" else "Light to move" }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("CHECKERS", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text(message, color = Color(0xFF9FB6D8), modifier = Modifier.padding(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { reset() }, label = { Text("New game") })
            AssistChip(onClick = { selected = -1 }, label = { Text("Clear selection") })
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF19233A)).padding(5.dp)) {
            for (r in 0..7) Row {
                for (c in 0..7) {
                    val i = r * 8 + c
                    val dark = (r + c) % 2 == 1
                    val piece = board[i]
                    val target = legal.any { it.to == i }
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(1.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(when { selected == i -> Color(0xFF397E9D); target -> Color(0xFF496C63); dark -> Color(0xFF52617B); else -> Color(0xFFE0D9C9) })
                        .clickable {
                            if (selected >= 0 && legal.any { it.to == i }) move(i)
                            else if (piece?.side == turn) selected = i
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
        Text("Mandatory captures • multi-jumps • kings • local 2-player", color = Color(0xFF8293B5), fontSize = 11.sp)
    }
}

private data class DraughtMove(val to: Int, val capture: Int)
private fun checkersStart(): List<Draught?> = List(64) { i ->
    val r = i / 8; val c = i % 8
    if ((r + c) % 2 == 1 && r < 3) Draught(2) else if ((r + c) % 2 == 1 && r > 4) Draught(1) else null
}
private fun checkersMoves(board: List<Draught?>, from: Int): List<DraughtMove> {
    val p = board[from] ?: return emptyList()
    val r = from / 8; val c = from % 8
    val dirs = if (p.king) listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1) else if (p.side == 1) listOf(1 to -1, 1 to 1) else listOf(-1 to -1, -1 to 1)
    val out = mutableListOf<DraughtMove>()
    for ((dr, dc) in dirs) {
        val nr = r + dr; val nc = c + dc
        if (nr !in 0..7 || nc !in 0..7) continue
        val n = nr * 8 + nc
        if (board[n] == null) out.add(DraughtMove(n, -1))
        else if (board[n]?.side != p.side) {
            val jr = nr + dr; val jc = nc + dc
            if (jr in 0..7 && jc in 0..7 && board[jr * 8 + jc] == null) out.add(DraughtMove(jr * 8 + jc, n))
        }
    }
    return out
}
private fun checkersCaptures(board: List<Draught?>, side: Int): List<Pair<Int, DraughtMove>> =
    board.indices.filter { board[it]?.side == side }.flatMap { from -> checkersMoves(board, from).filter { it.capture >= 0 }.map { from to it } }
