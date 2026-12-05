package com.elite2048.game

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF0A0D1B)
private val Panel = Color(0xFF1B2542)
private val Accent = Color(0xFF75D9FF)

private enum class HubPage { HOME, GAME_2048, TIC_TAC_TOE, CONNECT_FOUR, MUSIC }

@Composable
internal fun EliteGameHub() {
    var page by remember { mutableStateOf(HubPage.HOME) }
    when (page) {
        HubPage.HOME -> HubHome(
            on2048 = { page = HubPage.GAME_2048 },
            onTicTacToe = { page = HubPage.TIC_TAC_TOE },
            onConnectFour = { page = HubPage.CONNECT_FOUR },
            onMusic = { page = HubPage.MUSIC }
        )
        HubPage.GAME_2048 -> GameFrame("2048 ELITE", { page = HubPage.HOME }) { Game2048Screen() }
        HubPage.TIC_TAC_TOE -> GameFrame("TIC TAC TOE", { page = HubPage.HOME }) { TicTacToeGame() }
        HubPage.CONNECT_FOUR -> GameFrame("CONNECT FOUR", { page = HubPage.HOME }) { ConnectFourGame() }
        HubPage.MUSIC -> GameFrame("MUSIC PLAYER", { page = HubPage.HOME }) { LocalMusicPlayer() }
    }
}

@Composable
private fun HubHome(on2048: () -> Unit, onTicTacToe: () -> Unit, onConnectFour: () -> Unit, onMusic: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1C2C50), Night, Color(0xFF080A13))))
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text("ELITE", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
        Text("ARCADE", color = Accent, fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text("A pocket-sized collection of games", color = Color(0xFFABB8D8), fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        Text("PLAY NOW", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        val games = listOf(
            HubItem("2048", "Puzzle • Solo", "2048", Color(0xFF3B9ACB), on2048),
            HubItem("Tic Tac Toe", "Unbeatable offline AI • 2 players", "XO", Color(0xFF8C6AE8), onTicTacToe),
            HubItem("Connect Four", "Tactical AI • 2 players", "4", Color(0xFFE18A47), onConnectFour),
            HubItem("Phone Music", "Play audio from your device", "♫", Color(0xFF319E83), onMusic)
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            games.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.horizontalGradient(listOf(item.color.copy(alpha = .30f), Panel)))
                        .clickable { item.action() }.padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(58.dp).clip(RoundedCornerShape(17.dp)).background(item.color),
                        contentAlignment = Alignment.Center) {
                        Text(item.mark, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(15.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(item.subtitle, color = Color(0xFFB2BEDC), fontSize = 12.sp)
                    }
                    Text("›", color = Color.White, fontSize = 30.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("OFFLINE READY  •  MORE GAMES COMING IN FUTURE BUILDS", color = Color(0xFF68789F),
            fontSize = 9.sp, letterSpacing = 1.sp)
    }
}
private data class HubItem(val title: String, val subtitle: String, val mark: String, val color: Color, val action: () -> Unit)

@Composable
private fun GameFrame(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night)) {
        Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = Accent, fontSize = 30.sp, modifier = Modifier.clickable { onBack() }.padding(end = 14.dp))
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxSize()) { content() }
    }
}

@Composable
private fun TicTacToeGame() {
    var cells by remember { mutableStateOf(List(9) { "" }) }
    var turn by remember { mutableStateOf("X") }
    var vsBot by remember { mutableStateOf(true) }
    val lines = listOf(listOf(0,1,2),listOf(3,4,5),listOf(6,7,8),listOf(0,3,6),listOf(1,4,7),listOf(2,5,8),listOf(0,4,8),listOf(2,4,6))
    fun winnerOf(b: List<String>): String? = lines.firstNotNullOfOrNull { line -> if (b[line[0]].isNotEmpty() && line.all { b[it] == b[line[0]] }) b[line[0]] else null }
    val winner = winnerOf(cells)
    fun bestMove(board: List<String>): Int {
        fun minimax(b: List<String>, maximizing: Boolean): Int {
            when (winnerOf(b)) { "O" -> return 10; "X" -> return -10; null -> if (b.all { it.isNotEmpty() }) return 0 }
            val scores = b.indices.filter { b[it].isEmpty() }.map { i ->
                val next=b.toMutableList().also { it[i]=if(maximizing) "O" else "X" }
                minimax(next,!maximizing)
            }
            return if(maximizing) scores.maxOrNull() ?: 0 else scores.minOrNull() ?: 0
        }
        var best=-999; var choice=-1
        board.indices.filter { board[it].isEmpty() }.forEach { i ->
            val next=board.toMutableList().also { it[i]="O" }
            val value=minimax(next,false)
            if(value>best){best=value;choice=i}
        }
        return choice
    }
    fun play(i: Int) {
        if(i !in 0..8 || cells[i].isNotEmpty() || winner!=null || cells.all { it.isNotEmpty() } || turn!="X") return
        cells=cells.toMutableList().also { it[i]="X" }
        turn="O"
        if(vsBot && winnerOf(cells)==null && cells.any { it.isEmpty() }) {
            val move=bestMove(cells)
            if(move>=0) cells=cells.toMutableList().also { it[move]="O" }
            turn="X"
        }
    }
    Column(Modifier.fillMaxSize().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Text(winner?.let { if(it=="O" && vsBot) "AI wins this round" else "Player $it wins!" } ?: if(cells.all { it.isNotEmpty() }) "Draw game" else if(vsBot) "Your turn" else "Player $turn's turn",
            color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=vsBot,onClick={vsBot=true;cells=List(9){""};turn="X"},label={Text("Vs AI")})
            FilterChip(selected=!vsBot,onClick={vsBot=false;cells=List(9){""};turn="X"},label={Text("2 Players")})
        }
        Spacer(Modifier.height(20.dp))
        LazyVerticalGrid(columns=GridCells.Fixed(3),modifier=Modifier.fillMaxWidth().aspectRatio(1f),userScrollEnabled=false,
            verticalArrangement=Arrangement.spacedBy(9.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            items(9) { i ->
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(Panel)
                    .clickable(enabled=cells[i].isEmpty() && winner==null && cells.any { it.isEmpty() } && (!vsBot || turn=="X")){play(i)},
                    contentAlignment=Alignment.Center) {
                    Text(cells[i],color=if(cells[i]=="X") Accent else Color(0xFFFFB86B),fontSize=43.sp,fontWeight=FontWeight.Black)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Button(onClick={cells=List(9){""};turn="X"},colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF426A9D))){Text("New round")}
        Text(if(vsBot) "Perfect-play minimax opponent • offline" else "Two players • same device",color=Color(0xFF8998BA),modifier=Modifier.padding(top=12.dp))
    }
}

@Composable
private fun ConnectFourGame() {
    var cells by remember { mutableStateOf(List(42) { 0 }) }
    var turn by remember { mutableIntStateOf(1) }
    val winner = remember(cells) {
        var found = 0
        for (r in 0..5) for (c in 0..6) {
            val p = cells[r*7+c]
            if (p != 0 && found == 0) {
                val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
                if (dirs.any { (dr,dc) -> (1..3).all { k ->
                    val rr=r+dr*k; val cc=c+dc*k
                    rr in 0..5 && cc in 0..6 && cells[rr*7+cc] == p
                }}) found = p
            }
        }
        found
    }
    Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text(when { winner != 0 -> "Player $winner wins!"; cells.none { it == 0 } -> "Draw game"; else -> "Player $turn's turn" },
            color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF234A83)).padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0..5) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (c in 0..6) {
                    val value = cells[r*7+c]
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(50))
                        .background(when(value) { 1 -> Color(0xFFFFC857); 2 -> Color(0xFFFF6B6B); else -> Color(0xFF142B4D) })
                        .clickable(enabled = winner == 0 && cells.any { it == 0 }) {
                            val row = (5 downTo 0).firstOrNull { cells[it*7+c] == 0 }
                            if (row != null) {
                                cells = cells.toMutableList().also { it[row*7+c] = turn }
                                turn = if (turn == 1) 2 else 1
                            }
                        })
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = { cells = List(42) { 0 }; turn = 1 }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF426A9D))) {
            Text("New game")
        }
        Text("Two players • same device", color = Color(0xFF8998BA), modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun LocalMusicPlayer() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("elite_music", 0) }
    var audioUri by remember { mutableStateOf(prefs.getString("audio_uri", null)?.let(Uri::parse)) }
    var title by remember { mutableStateOf(prefs.getString("audio_title", "No track selected") ?: "No track selected") }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            audioUri = uri
            title = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Selected audio"
            prefs.edit().putString("audio_uri", uri.toString()).putString("audio_title", title).apply()
            player?.release(); player = null; playing = false; error = null
        }
    }
    DisposableEffect(audioUri) {
        onDispose { player?.release(); player = null }
    }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(150.dp).clip(RoundedCornerShape(35.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF35B89A), Color(0xFF245A78)))),
            contentAlignment = Alignment.Center) {
            Text("♫", color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(25.dp))
        Text("YOUR MUSIC", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
        Text(title, color = Color(0xFFB6C5E5), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(22.dp))
        Button(onClick = { picker.launch(arrayOf("audio/*")) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF287E75))) {
            Text("Choose audio from phone")
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(enabled = audioUri != null, onClick = {
                error = null
                try {
                    if (player == null) {
                        val p = MediaPlayer()
                        player = p
                        p.setDataSource(context, audioUri!!)
                        p.setOnPreparedListener { it.start(); playing = true }
                        p.setOnCompletionListener { playing = false }
                        p.setOnErrorListener { _, _, _ -> error = "This audio file could not be played."; playing = false; true }
                        p.prepareAsync()
                    } else if (playing) {
                        player?.pause(); playing = false
                    } else {
                        player?.start(); playing = true
                    }
                } catch (_: Exception) { error = "Could not open this audio file."; playing = false }
            }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF426A9D))) {
                Text(if (playing) "Pause" else "Play")
            }
            OutlinedButton(enabled = audioUri != null, onClick = {
                player?.stop(); player?.release(); player = null; playing = false
            }) { Text("Stop", color = Color.White) }
        }
        error?.let { Text(it, color = Color(0xFFFF8B8B), modifier = Modifier.padding(top = 12.dp)) }
        Text("Only the audio file you select is accessed. No broad storage permission is needed.",
            color = Color(0xFF7F90B5), fontSize = 11.sp, lineHeight = 16.sp,
            modifier = Modifier.padding(top = 22.dp))
    }
}
