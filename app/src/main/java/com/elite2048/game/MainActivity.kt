package com.elite2048.game

import android.os.Bundle
import android.view.View
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import kotlin.math.abs
import kotlin.random.Random

private fun applyImmersiveSystemBars(activity: android.app.Activity) {
    @Suppress("DEPRECATION")
    activity.window.decorView.systemUiVisibility =
        View.SYSTEM_UI_FLAG_FULLSCREEN or
        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
}

internal fun setMultiplayerImmersive(context: Context, enabled: Boolean) {
    val activity = context as? android.app.Activity ?: return
    activity.runOnUiThread {
        activity.requestedOrientation = if (enabled)
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        // Keep status bar (clock, battery and notifications) and navigation bar
        // hidden throughout the app, even after multiplayer disconnects.
        applyImmersiveSystemBars(activity)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        applyImmersiveSystemBars(this)
        setContent { EliteGameHub() }
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveSystemBars(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveSystemBars(this)
    }
}

private enum class Move { LEFT, RIGHT, UP, DOWN }
private data class Snapshot(val board: List<Int>, val score: Int)

@Composable
internal fun Game2048Screen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("elite2048", 0) }
    val saved = remember {
        runCatching {
            val a = JSONArray(prefs.getString("board", "[]"))
            List(16) { a.optInt(it, 0) }
        }.getOrDefault(List(16) { 0 })
    }
    var board by remember { mutableStateOf(if (saved.size == 16 && saved.any { it != 0 }) saved else freshBoard()) }
    var score by remember { mutableIntStateOf(prefs.getInt("score", 0)) }
    var best by remember { mutableIntStateOf(prefs.getInt("best", 0)) }
    var undo by remember { mutableStateOf<Snapshot?>(null) }
    var won by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) }

    fun save() {
        prefs.edit().putString("board", JSONArray(board).toString())
            .putInt("score", score).putInt("best", best).apply()
    }
    fun restart() {
        board = freshBoard(); score = 0; undo = null; won = false; over = false; save()
    }
    fun play(direction: Move) {
        val (moved, gained) = slide(board, direction)
        if (moved == board) return
        undo = Snapshot(board, score)
        board = spawn(moved)
        score += gained
        if (score > best) best = score
        if (board.any { it >= 2048 }) won = true
        over = !hasMoves(board)
        save()
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101827), Color(0xFF050609), Color(0xFF020306))))
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameArtwork(0,"2048")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("2048", color = Color.White, fontSize = 39.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                Text("E L I T E", color = Color(0xFF8799AD), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            }
            ScoreCard("SCORE", score)
            Spacer(Modifier.width(8.dp))
            ScoreCard("BEST", best)
        }
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("↶  Undo", Modifier.weight(1f), undo != null) {
                undo?.let { board = it.board; score = it.score; undo = null; over = false; save() }
            }
            GlassButton("↻  New Game", Modifier.weight(1f)) { restart() }
        }
        Spacer(Modifier.height(18.dp))
        Text("JOIN THE TILES. REACH 2048.", color = Color(0xFF8997C0), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))

        BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(25.dp))
                .background(Color(0xAA111722)).border(1.dp, Color(0x447CE8E0), RoundedCornerShape(25.dp))
                .padding(9.dp)
                .pointerInput(board) {
                    var dx = 0f; var dy = 0f
                    detectDragGestures(onDragEnd = {
                        if (abs(dx) > abs(dy) && abs(dx) > 24f) play(if (dx > 0) Move.RIGHT else Move.LEFT)
                        else if (abs(dy) > 24f) play(if (dy > 0) Move.DOWN else Move.UP)
                        dx = 0f; dy = 0f
                    }) { change, drag -> change.consume(); dx += drag.x; dy += drag.y }
                }
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4), modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) { items(board) { value -> Tile(value) } }

            if (over || won) {
                Column(Modifier.fillMaxSize().background(Color(0xDD0A0D1B), RoundedCornerShape(18.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(if (won) "2048 REACHED!" else "NO MORE MOVES", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Text(if (won) "Excellent run." else "Give it another try.", color = Color(0xFFB8C5EA))
                    Spacer(Modifier.height(14.dp))
                    GlassButton("Play again", Modifier.width(160.dp)) { restart() }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("HOW TO PLAY", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, fontSize = 12.sp)
        Spacer(Modifier.height(7.dp))
        Text("Swipe in any direction to move the tiles. Matching numbers merge into one. Reach 2048 to win!",
            color = Color(0xFF9BA8C8), fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.weight(1f))
        Text("DESIGNED TO FLOW  •  BUILT TO PLAY", color = Color(0xFF586585), fontSize = 9.sp, letterSpacing = 1.5.sp)
    }
}

@Composable
private fun ScoreCard(label: String, value: Int) {
    Column(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xAA151D29))
        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
        .padding(horizontal = 13.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF9EACD1), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value.toString(), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun GlassButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(15.dp), color = Color(0x663B6670),
        border = BorderStroke(1.dp, Color(0x44FFFFFF))) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (enabled) Color.White else Color(0xFF69738F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Tile(value: Int) {
    val target = tileColor(value)
    val color by animateColorAsState(target, tween(180), label = "tileColor")
    val shape = RoundedCornerShape(14.dp)
    val tileModifier = Modifier.aspectRatio(1f).clip(shape).then(
        if (value == 0) Modifier.background(Color(0x332D3858))
        else Modifier.background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.78f))))
            .border(1.dp, Color(0x55FFFFFF), shape)
    )
    Box(tileModifier, contentAlignment = Alignment.Center) {
        AnimatedContent(value, transitionSpec = { fadeIn(tween(100)) togetherWith fadeOut(tween(70)) }, label = "tileNumber") { n ->
            if (n != 0) Text(n.toString(), color = if (n <= 4) Color(0xFF172039) else Color.White,
                fontSize = when { n >= 1024 -> 18.sp; n >= 128 -> 22.sp; else -> 27.sp },
                fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

private fun tileColor(n: Int): Color = when (n) {
    0 -> Color.Transparent
    2 -> Color(0xFFB8E6FF); 4 -> Color(0xFF86D9F5); 8 -> Color(0xFF42C9D8)
    16 -> Color(0xFF35D6B2); 32 -> Color(0xFF55D889); 64 -> Color(0xFFA6DC55)
    128 -> Color(0xFFFFD166); 256 -> Color(0xFFFFA45B); 512 -> Color(0xFFFF806E)
    1024 -> Color(0xFFB58BFF); else -> Color(0xFFEC76D1)
}

private fun freshBoard(): List<Int> = spawn(spawn(List(16) { 0 }))
private fun spawn(board: List<Int>): List<Int> {
    val empty = board.indices.filter { board[it] == 0 }
    if (empty.isEmpty()) return board
    return board.toMutableList().also { it[empty.random()] = if (Random.nextFloat() < .9f) 2 else 4 }
}

private fun slide(board: List<Int>, direction: Move): Pair<List<Int>, Int> {
    val result = board.toMutableList()
    var points = 0
    for (line in 0..3) {
        val indexes = when (direction) {
            Move.LEFT -> (0..3).map { line * 4 + it }
            Move.RIGHT -> (3 downTo 0).map { line * 4 + it }
            Move.UP -> (0..3).map { it * 4 + line }
            Move.DOWN -> (3 downTo 0).map { it * 4 + line }
        }
        val source = indexes.map { board[it] }.filter { it != 0 }
        val merged = mutableListOf<Int>()
        var i = 0
        while (i < source.size) {
            if (i + 1 < source.size && source[i] == source[i + 1]) {
                val value = source[i] * 2
                merged.add(value); points += value; i += 2
            } else { merged.add(source[i]); i++ }
        }
        while (merged.size < 4) merged.add(0)
        indexes.forEachIndexed { index, cell -> result[cell] = merged[index] }
    }
    return result to points
}

private fun hasMoves(board: List<Int>): Boolean {
    if (board.any { it == 0 }) return true
    for (r in 0..3) for (c in 0..3) {
        val i = r * 4 + c
        if (c < 3 && board[i] == board[i + 1]) return true
        if (r < 3 && board[i] == board[i + 4]) return true
    }
    return false
}
