package com.elite2048.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject

private data class Draught(val side: Int, val king: Boolean = false)
private data class DraughtMove(val from: Int, val to: Int, val capture: Int = -1)
private data class DraughtState(val board: List<Draught?>, val side: Int)

private fun checkersToJson(board:List<Draught?>,side:Int,forced:Int):String {
 val encoded=board.joinToString("") { p -> if(p==null) ".." else "${p.side}${if(p.king) 1 else 0}" }
 return JSONObject().put("type","game_checkers_state").put("board",encoded).put("side",side).put("forced",forced).toString()
}
private fun checkersFromJson(raw:String):Triple<List<Draught?>,Int,Int>?=runCatching {
 val j=JSONObject(raw);val encoded=j.getString("board");require(encoded.length==128)
 val b=(0 until 64).map{i->val v=encoded.substring(i*2,i*2+2);if(v=="..")null else Draught(v[0].digitToInt(),v[1]=='1')}
 Triple(b,j.getInt("side"),j.optInt("forced",-1))
}.getOrNull()

@Composable
internal fun CheckersGame() {
    var board by remember { mutableStateOf(checkersStart()) }
    var selected by remember { mutableIntStateOf(-1) }
    var turn by remember { mutableIntStateOf(1) }
    var locked by remember { mutableIntStateOf(-1) }
    var vsBot by remember { mutableStateOf(true) }
    var thinking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Your turn — Dark") }
    var bluetoothRole by remember { mutableIntStateOf(0) }
    var incomingState by remember { mutableStateOf("") }
    DisposableEffect(Unit) {
        BluetoothMusicSync.setGameListener { incomingState = it }
        onDispose { BluetoothMusicSync.setGameListener(null) }
    }
    LaunchedEffect(incomingState) {
        if(incomingState.isNotBlank()) checkersFromJson(incomingState)?.let { remote ->
            board=remote.first;turn=remote.second;locked=remote.third;selected=locked
            thinking=false
        }
    }
    val moves = remember(board, turn, locked) { checkersLegalMoves(board, turn, locked) }
    val selectedMoves = moves.filter { it.from == selected }
    val winner = remember(board) { checkersWinner(board) }

    fun reset() {
        board = checkersStart(); selected = -1; turn = 1; locked = -1
        thinking = false; message = if (vsBot && bluetoothRole==0) "Your turn — Dark" else "Dark moves first"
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
            message = if (turn == 1) "Your turn — Dark" else if (vsBot && bluetoothRole==0) "AI is thinking…" else "Light moves"
        }
        if(bluetoothRole!=0) BluetoothMusicSync.sendGame(checkersToJson(board,turn,locked))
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top) {
  GameArtwork(2,"Checkers")
        Text("CHECKERS", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text(when {
            winner == 1 -> "Dark wins!"
            winner == 2 -> if (vsBot) "AI wins!" else "Light wins!"
            thinking -> "AI is thinking…"
            else -> message
        }, color = Color(0xFF9FB6D8), modifier = Modifier.padding(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = vsBot && bluetoothRole==0, onClick = { bluetoothRole=0;vsBot = true; reset() }, label = { Text("Vs AI") })
            FilterChip(selected = !vsBot && bluetoothRole==0, onClick = { bluetoothRole=0;vsBot = false; reset() }, label = { Text("2 Players") })
            AssistChip(onClick = { reset() }, label = { Text("New game") })
        }
        BluetoothGamePanel(onConnected={BluetoothMusicSync.sendGame(checkersToJson(board,turn,locked))}) { role -> bluetoothRole=role;vsBot=false;selected=-1;reset() }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF111722)).padding(5.dp)) {
            for (r in 0..7) Row {
                for (c in 0..7) {
                    val i = r * 8 + c
                    val piece = board[i]
                    val target = selectedMoves.any { it.to == i }
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(1.dp).clip(RoundedCornerShape(5.dp))
                        .background(when { selected == i -> Color(0xFF397E9D); target -> Color(0xFF496C63)
                            (r + c) % 2 == 1 -> Color(0xFF52617B); else -> Color(0xFFE0D9C9) })
                        .clickable(enabled = winner == 0 && !thinking && (if(bluetoothRole==0) (!vsBot || turn == 1) else turn==bluetoothRole)) {
                            val chosen = selectedMoves.firstOrNull { it.to == i }
                            if (chosen != null) apply(chosen)
                            else if (piece?.side == turn && (locked == -1 || locked == i)) selected = i
                        }, contentAlignment = Alignment.Center) {
                        if (piece != null) {
                            Box(Modifier.fillMaxSize(.82f).clip(RoundedCornerShape(50))
                                .background(Brush.verticalGradient(if (piece.side == 1)
                                    listOf(Color(0xFF68788D),Color(0xFF171E2B),Color(0xFF080C14))
                                    else listOf(Color(0xFFFFFFFF),Color(0xFFE9D9B9),Color(0xFF9C8056))))
                                .border(1.5.dp,if(piece.side==1)Color(0xFF9DB4C9)else Color(0xFFFFF1D2),RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center) {
                                Box(Modifier.fillMaxSize(.76f).clip(RoundedCornerShape(50))
                                    .border(1.dp,if(piece.side==1)Color(0x6679E8E0)else Color(0x66A57A43),RoundedCornerShape(50)),
                                    contentAlignment=Alignment.Center) {
                                    if (piece.king) Text("♛", color = if (piece.side == 1) Color(0xFFFFD36B) else Color(0xFF9A6B25), fontSize = 20.sp)
                                }
                            }
                        } else if (target) Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha=.8f)))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(if (bluetoothRole!=0) "Bluetooth multiplayer • forced captures • multi-jumps • kings" else if (vsBot) "Offline AI • mandatory captures • multi-jumps • kings" else "Local 2-player • mandatory captures • multi-jumps • kings",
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
        val value = (if (p.king) 175 else 100) + advance * 3 +
            (if (i / 8 in 2..5 && i % 8 in 2..5) 5 else 0)
        if (p.side == 2) value else -value
    }
    fun search(b: List<Draught?>, side: Int, depth: Int, alphaIn: Int, betaIn: Int, forcedFrom: Int = -1): Int {
        val winner = checkersWinner(b)
        if (winner != 0) return if (winner == 2) 10000 + depth else -10000 - depth
        if (depth == 0 && forcedFrom < 0) return evaluate(b)
        val options = checkersLegalMoves(b, side, forcedFrom)
        if (options.isEmpty()) return if (side == 2) -10000 else 10000
        var alpha = alphaIn
        var beta = betaIn
        if (side == 2) {
            var best = Int.MIN_VALUE
            for (m in options) {
                val (next, more) = checkersApply(b, m)
                val value = search(next, if (more) side else 1, if (more) depth else depth - 1,
                    alpha, beta, if (more) m.to else -1)
                best = maxOf(best, value); alpha = maxOf(alpha, best)
                if (alpha >= beta) break
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (m in options) {
                val (next, more) = checkersApply(b, m)
                val value = search(next, if (more) side else 2, if (more) depth else depth - 1,
                    alpha, beta, if (more) m.to else -1)
                best = minOf(best, value); beta = minOf(beta, best)
                if (alpha >= beta) break
            }
            return best
        }
    }
    return moves.maxByOrNull { move ->
        val (next, more) = checkersApply(board, move)
        search(next, if (more) 2 else 1, if (more) 3 else 2,
            Int.MIN_VALUE, Int.MAX_VALUE, if (more) move.to else -1)
    }
}
