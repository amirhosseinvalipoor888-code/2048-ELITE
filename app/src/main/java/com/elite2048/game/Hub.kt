package com.elite2048.game

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

private val Night = Color(0xFF050609)
private val Panel = Color(0xCC111722)
private val Accent = Color(0xFF65E8E0)

private enum class HubPage { HOME, GAME_2048, TIC_TAC_TOE, CONNECT_FOUR, CHECKERS, CHESS, BACKGAMMON, MUSIC, MULTIPLAYER }

@Composable
internal fun EliteGameHub() {
    val context = LocalContext.current
    val profilePrefs = remember { context.getSharedPreferences("elite_profile", 0) }
    var registered by remember { mutableStateOf(profilePrefs.getBoolean("registered", false)) }
    var displayName by remember { mutableStateOf(profilePrefs.getString("display_name", "") ?: "") }
    if (!registered) {
        ArcadeSignupScreen { name, username ->
            profilePrefs.edit().putBoolean("registered", true).putString("display_name", name)
                .putString("username", username).apply()
            displayName = name
            registered = true
        }
        return
    }
    var page by remember { mutableStateOf(HubPage.HOME) }
    when (page) {
        HubPage.HOME -> HubHome(
            on2048 = { page = HubPage.GAME_2048 },
            onTicTacToe = { page = HubPage.TIC_TAC_TOE },
            onConnectFour = { page = HubPage.CONNECT_FOUR },
            onCheckers = { page = HubPage.CHECKERS },
            onChess = { page = HubPage.CHESS },
            onBackgammon = { page = HubPage.BACKGAMMON },
            onMusic = { page = HubPage.MUSIC },
            onMultiplayer = { page = HubPage.MULTIPLAYER },
            displayName = displayName
        )
        HubPage.GAME_2048 -> GameFrame("2048 ELITE", { page = HubPage.HOME }) { Game2048Screen() }
        HubPage.TIC_TAC_TOE -> GameFrame("TIC TAC TOE", { page = HubPage.HOME }) { TicTacToeGame() }
        HubPage.CONNECT_FOUR -> GameFrame("CONNECT FOUR", { page = HubPage.HOME }) { ConnectFourGame() }
        HubPage.CHECKERS -> GameFrame("CHECKERS", { page = HubPage.HOME }) { CheckersGame() }
        HubPage.CHESS -> GameFrame("CHESS", { page = HubPage.HOME }) { ChessGame() }
        HubPage.BACKGAMMON -> GameFrame("BACKGAMMON", { page = HubPage.HOME }) { BackgammonGame() }
        HubPage.MUSIC -> GameFrame("MUSIC PLAYER", { page = HubPage.HOME }) { LocalMusicPlayer() }
        HubPage.MULTIPLAYER -> GameFrame("LOCAL MULTIPLAYER", { page = HubPage.HOME }) { LocalMultiplayerHub(onSelect = { page = it }) }
    }
}

@Composable
private fun ArcadeSignupScreen(onCreate:(String,String)->Unit){
 var name by remember{mutableStateOf("")};var username by remember{mutableStateOf("")};var error by remember{mutableStateOf("")}
 val fc=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.White,unfocusedTextColor=Color(0xFFE5EAF4),focusedBorderColor=Accent,unfocusedBorderColor=Color(0x557E91A8),focusedLabelColor=Accent,unfocusedLabelColor=Color(0xFF8997AA),cursorColor=Accent)
 CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl){
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101A2B),Color(0xFF070A10),Color(0xFF020306))))){
   Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
    Box(Modifier.size(104.dp).clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(Color(0x5539DCE0),Color(0x553B286F),Color(0x22101420)))).border(1.dp,Brush.linearGradient(listOf(Accent,Color(0xFF9B6BFF))),RoundedCornerShape(32.dp)),contentAlignment=Alignment.Center){Text("EA",color=Color.White,fontSize=37.sp,fontWeight=FontWeight.Black,letterSpacing=(-2).sp)}
    Spacer(Modifier.height(24.dp))
    Text("به ELITE ARCADE خوش آمدید",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Black,textAlign=TextAlign.Center)
    Text("بازی را شروع کن؛ وارد دنیای تاریک و شیشه‌ای ELITE شو",color=Color(0xFF9DAFC4),fontSize=13.sp,textAlign=TextAlign.Center,modifier=Modifier.padding(top=9.dp,bottom=25.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Brush.linearGradient(listOf(Color(0xDD17212E),Color(0xCC0D121C),Color(0xDD171323)))).border(1.dp,Brush.linearGradient(listOf(Color(0x8879F5ED),Color(0x445C6C9C),Color(0x668D65FF))),RoundedCornerShape(30.dp)).padding(20.dp)){
     Text("ساخت حساب کاربری",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
     Text("فقط یک‌بار ثبت‌نام کن و وارد مجموعه بازی‌ها شو.",color=Color(0xFF8F9EB1),fontSize=12.sp,modifier=Modifier.padding(top=5.dp,bottom=17.dp))
     OutlinedTextField(value=name,onValueChange={name=it;error=""},modifier=Modifier.fillMaxWidth(),label={Text("نام نمایشی")},singleLine=true,shape=RoundedCornerShape(17.dp),colors=fc)
     Spacer(Modifier.height(12.dp))
     OutlinedTextField(value=username,onValueChange={username=it.filter{ch->ch.isLetterOrDigit()||ch=='_'};error=""},modifier=Modifier.fillMaxWidth(),label={Text("نام کاربری")},singleLine=true,shape=RoundedCornerShape(17.dp),colors=fc,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Ascii),leadingIcon={Text("@",color=Accent,fontWeight=FontWeight.Bold)})
     if(error.isNotBlank())Text(error,color=Color(0xFFFF8795),fontSize=12.sp,modifier=Modifier.padding(top=8.dp))
     Spacer(Modifier.height(18.dp))
     Surface(onClick={when{name.trim().length<2->error="نام نمایشی را کامل وارد کن.";username.trim().length<3->error="نام کاربری باید حداقل ۳ حرف باشد.";else->onCreate(name.trim(),username.trim())}},modifier=Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(17.dp),color=Color.Transparent,border=BorderStroke(1.dp,Color(0xAA65E8E0))){Box(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF167F83),Color(0xFF3153A0),Color(0xFF6741A0)))),contentAlignment=Alignment.Center){Text("ساخت حساب و شروع بازی",color=Color.White,fontWeight=FontWeight.Bold,fontSize=15.sp)}}
    }
    Text("بدون کد تأیید • اطلاعات حساب فقط روی همین دستگاه ذخیره می‌شود",color=Color(0xFF69798E),fontSize=10.sp,textAlign=TextAlign.Center,modifier=Modifier.padding(top=18.dp))
   }
  }
 }
}

@Composable
private fun HubHome(on2048:()->Unit,onTicTacToe:()->Unit,onConnectFour:()->Unit,onCheckers:()->Unit,onChess:()->Unit,onBackgammon:()->Unit,onMusic:()->Unit,onMultiplayer:()->Unit,displayName:String){
 var showSettings by remember { mutableStateOf(false) }
 var showStats by remember { mutableStateOf(false) }
 val games=listOf(
  HubItem("2048","Merge & Grow","2048",Color(0xFFFFB34F),on2048),
  HubItem("Chess","Think & Win","♚",Color(0xFFB99BFF),onChess),
  HubItem("Checkers","Strategize & Win","●",Color(0xFFE78BC7),onCheckers),
  HubItem("Backgammon","Roll & Play","⚄",Color(0xFFFFC56D),onBackgammon),
  HubItem("Connect Four","Connect & Win","●",Color(0xFF48BFFF),onConnectFour),
  HubItem("Tic Tac Toe","Play & Win","✕",Color(0xFF45E6E0),onTicTacToe)
 )
 Box(Modifier.fillMaxSize().background(Color(0xFF02030A))){
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=12.dp,end=12.dp,top=12.dp,bottom=112.dp)){
   Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){
     Text("ELITE",color=Color.White,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=5.sp)
     Text("ARCADE",color=Color(0xFFC28BFF),fontSize=30.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp,lineHeight=32.sp)
     Text("—  Play  •  Connect  •  Enjoy  —",color=Color(0xFFA9A7C0),fontSize=9.sp,letterSpacing=.3.sp)
    }
    Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
     GlassRoundButton("♫",Color(0xFFB879FF)){onMusic()}
     GlassRoundButton("▥",Color(0xFF7CCBFF)){showStats=true}
     GlassRoundButton("⚙",Color(0xFFB6D7FF)){showSettings=true}
    }
   }
   Spacer(Modifier.height(13.dp))
   // Cinematic hero panel: layered planet glow, chess king and knight silhouettes.
   Box(Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(24.dp))
    .background(Brush.linearGradient(listOf(Color(0xFF08091B),Color(0xFF10102B),Color(0xFF020711))))
    .border(1.dp,Brush.linearGradient(listOf(Color(0xFFB67AFF),Color(0xFF4D8BFF),Color(0xFF37D9E7))),RoundedCornerShape(24.dp))){
    Box(Modifier.align(Alignment.CenterEnd).padding(end=18.dp).size(190.dp).clip(RoundedCornerShape(100.dp))
     .background(Brush.radialGradient(listOf(Color(0x995B4BBD),Color(0x55313C83),Color(0x00101630)))))
    Box(Modifier.align(Alignment.CenterEnd).padding(end=35.dp).size(150.dp).clip(RoundedCornerShape(100.dp))
     .background(Brush.radialGradient(listOf(Color(0x553E8DFF),Color(0x223E4C91),Color.Transparent))))
    Text("♞",Modifier.align(Alignment.BottomEnd).padding(end=25.dp,bottom=20.dp),fontSize=78.sp,color=Color(0xFFE6D9FF))
    Text("♚",Modifier.align(Alignment.CenterEnd).padding(end=83.dp,bottom=20.dp),fontSize=104.sp,color=Color(0xFFF4ECFF))
    Box(Modifier.align(Alignment.CenterEnd).padding(end=52.dp).width(125.dp).height(2.dp)
     .background(Brush.horizontalGradient(listOf(Color.Transparent,Color(0xFF9D57FF),Color(0xFF66CFFF),Color.Transparent))))
    Column(Modifier.align(Alignment.CenterStart).padding(start=18.dp).width(175.dp)){
     Text("THE",color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp)
     Text("ELITE",color=Color(0xFFEDE5FF),fontSize=30.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
     Text("PLAYGROUND",color=Color(0xFFC18AFF),fontSize=18.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
     Text("Your next move starts here.",color=Color(0xFFA9B1C9),fontSize=9.sp,modifier=Modifier.padding(top=7.dp))
     Spacer(Modifier.height(13.dp))
     Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){repeat(3){Box(Modifier.size(if(it==0)7.dp else 5.dp).clip(RoundedCornerShape(50)).background(if(it==0)Color(0xFFC27BFF)else Color(0xFF626A94)))}}
    }
   }
   Spacer(Modifier.height(17.dp))
   Row(verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){
     Text("CHOOSE YOUR ARENA",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
     Text("Six ways to challenge yourself",color=Color(0xFF9A9BB2),fontSize=9.sp,modifier=Modifier.padding(top=3.dp))
    }
    Text("● OFFLINE READY",color=Color(0xFF73E6D9),fontSize=8.sp,fontWeight=FontWeight.Bold)
   }
   Spacer(Modifier.height(11.dp))
   games.chunked(2).forEach { rowItems ->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
     rowItems.forEach { item ->
      Column(Modifier.weight(1f).height(184.dp).clip(RoundedCornerShape(23.dp))
       .background(Brush.verticalGradient(listOf(item.color.copy(alpha=.20f),Color(0xFF101222),Color(0xFF03050D))))
       .border(1.dp,Brush.linearGradient(listOf(item.color.copy(alpha=.95f),Color(0xFF222A54),Color(0xFF36CFEA))),RoundedCornerShape(23.dp))
       .clickable{item.action()}.padding(9.dp)){
       Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(17.dp))
        .background(Brush.radialGradient(listOf(item.color.copy(alpha=.27f),Color(0xFF090B1A),Color(0xFF02040B)))),
        contentAlignment=Alignment.Center){
        ArcadeArtwork(item.title,item.color)
       }
       Row(Modifier.fillMaxWidth().padding(start=2.dp,top=5.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){
         Text(item.title,color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
         Text(item.subtitle,color=Color(0xFFB2B0C7),fontSize=9.sp,modifier=Modifier.padding(top=3.dp))
        }
        Box(Modifier.size(29.dp).clip(RoundedCornerShape(50)).background(Color(0x4410182B))
         .border(1.dp,Brush.linearGradient(listOf(item.color,Color(0xFF7ADFFF))),RoundedCornerShape(50)),contentAlignment=Alignment.Center){
         Text("›",color=Color.White,fontSize=23.sp,lineHeight=23.sp)
        }
       }
      }
     }
    }
    Spacer(Modifier.height(9.dp))
   }
   // Wide neon music deck with genuine entry into the full music player.
   Row(Modifier.fillMaxWidth().height(91.dp).clip(RoundedCornerShape(22.dp))
    .background(Brush.horizontalGradient(listOf(Color(0xFF160B2D),Color(0xFF080D1C),Color(0xFF061C2B))))
    .border(1.dp,Brush.linearGradient(listOf(Color(0xFFB65BFF),Color(0xFF4259C8),Color(0xFF32D6E8))),RoundedCornerShape(22.dp))
    .clickable{onMusic()}.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
    Text("♫",color=Color(0xFFD58AFF),fontSize=48.sp)
    Column(Modifier.weight(1f).padding(start=9.dp)){
     Text("Music Player",color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
     Text("Listen to Your Music",color=Color(0xFFA7A8C1),fontSize=9.sp,modifier=Modifier.padding(top=3.dp))
    }
    Row(Modifier.clip(RoundedCornerShape(30.dp)).background(Color(0x66050715))
     .border(1.dp,Color(0x557A78C8),RoundedCornerShape(30.dp)).padding(horizontal=7.dp,vertical=7.dp),
     verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
     MiniMusicControl("|◀"){onMusic()}
     MiniMusicControl("▶",true){onMusic()}
     MiniMusicControl("▶|"){onMusic()}
    }
   }
  }
  // Persistent three-section glass dock, just like the reference.
  Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start=12.dp,end=12.dp,bottom=10.dp)
   .height(76.dp).clip(RoundedCornerShape(38.dp))
   .background(Brush.horizontalGradient(listOf(Color(0xF5100924),Color(0xF50A1022),Color(0xF5061B29))))
   .border(1.dp,Brush.linearGradient(listOf(Color(0xFFB45DFF),Color(0xFF4D6FD8),Color(0xFF39D9EA))),RoundedCornerShape(38.dp))
   .padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
   DockItem("🎮","Games",true,Modifier.weight(1f)){}
   Box(Modifier.width(1.dp).height(37.dp).background(Color(0x665D6A9C)))
   DockItem("♫","Music",false,Modifier.weight(1f)){onMusic()}
   Box(Modifier.width(1.dp).height(37.dp).background(Color(0x665D6A9C)))
   DockItem("♧","Multiplayer",false,Modifier.weight(1f)){onMultiplayer()}
  }
  if(showSettings) AlertDialog(onDismissRequest={showSettings=false},containerColor=Color(0xFF101222),
   title={Text("ELITE ARCADE SETTINGS",color=Color.White)},
   text={Text("Neon glass theme • Local profile: ${displayName.ifBlank{"Guest"}}",color=Color(0xFFB8C3D4))},
   confirmButton={TextButton(onClick={showSettings=false}){Text("Done",color=Color(0xFFC28BFF))}})
  if(showStats) AlertDialog(onDismissRequest={showStats=false},containerColor=Color(0xFF101222),
   title={Text("YOUR ARCADE",color=Color.White)},
   text={Text("Six games • Offline play available • Music library stored on this device",color=Color(0xFFB8C3D4))},
   confirmButton={TextButton(onClick={showStats=false}){Text("Close",color=Color(0xFF70DDE8))}})
 }
}

@Composable
private fun GlassRoundButton(icon:String,tint:Color,onClick:()->Unit){
 Box(Modifier.size(39.dp).clip(RoundedCornerShape(50))
  .background(Brush.radialGradient(listOf(Color(0xFF242044),Color(0xFF070A14))))
  .border(1.dp,Brush.linearGradient(listOf(tint.copy(alpha=.9f),Color(0x887D9BCE))),RoundedCornerShape(50))
  .clickable{onClick()},contentAlignment=Alignment.Center){
  Text(icon,color=Color.White,fontSize=21.sp,fontWeight=FontWeight.Medium)
 }
}

@Composable
private fun MiniMusicControl(icon:String,primary:Boolean=false,onClick:()->Unit){
 Box(Modifier.size(if(primary)48.dp else 31.dp).clip(RoundedCornerShape(50))
  .background(if(primary)Brush.radialGradient(listOf(Color(0xFF5C1C9A),Color(0xFF100B24))) else Brush.radialGradient(listOf(Color(0x443A426F),Color(0x220A1020))))
  .border(1.dp,if(primary)Color(0xFFB66CFF)else Color(0x557F9BC8),RoundedCornerShape(50))
  .clickable{onClick()},contentAlignment=Alignment.Center){
  Text(icon,color=Color.White,fontSize=if(primary)20.sp else 12.sp,fontWeight=FontWeight.Bold)
 }
}

@Composable
private fun DockItem(icon:String,label:String,selected:Boolean,modifier:Modifier=Modifier,onClick:()->Unit){
 Column(modifier.fillMaxHeight().clickable{onClick()},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  Text(icon,color=if(selected)Color(0xFFD27CFF)else Color(0xFFB9C1D8),fontSize=24.sp)
  Text(label,color=if(selected)Color(0xFFD27CFF)else Color(0xFFB9C1D8),fontSize=10.sp,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)
 }
}

@Composable
private fun ArcadeArtwork(title:String,accent:Color){
 when(title){
  "2048" -> Row(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
   listOf("2","8","16","4","2048").forEachIndexed{i,v->Box(Modifier.size(if(i==4)43.dp else 35.dp).clip(RoundedCornerShape(9.dp))
    .background(Brush.verticalGradient(listOf(accent.copy(alpha=.9f),Color(0xFF25113D))))
    .border(1.dp,Color(0xFFFFD18A),RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){
    Text(v,color=Color.White,fontSize=if(v=="2048")10.sp else 14.sp,fontWeight=FontWeight.Black)
   }}
  }
  "Chess" -> Row(horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
   Text("♚",color=Color(0xFFF0E8FF),fontSize=62.sp);Text("♞",color=Color(0xFFC8B6FF),fontSize=53.sp)
  }
  "Checkers" -> Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
   repeat(2){r->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){repeat(3){c->Box(Modifier.size(28.dp).clip(RoundedCornerShape(50))
    .background(if((r+c)%2==0)Brush.radialGradient(listOf(Color.White,Color(0xFFB5B7D1)))else Brush.radialGradient(listOf(Color(0xFF22243B),Color.Black)))
    .border(1.dp,Color(0xFFB8A7FF),RoundedCornerShape(50)))}}}
  }
  "Backgammon" -> Column(horizontalAlignment=Alignment.CenterHorizontally){
   Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){repeat(2){Text("⚄",color=Color.White,fontSize=32.sp)}}
   Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){repeat(5){i->Box(Modifier.width(9.dp).height(25.dp).background(if(i%2==0)Color(0xFFB67AFF)else Color(0xFF56CFE1),RoundedCornerShape(3.dp)))}}
  }
  "Connect Four" -> Column(verticalArrangement=Arrangement.spacedBy(4.dp),modifier=Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF172E67)).padding(5.dp)){
   repeat(3){r->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){repeat(6){c->Box(Modifier.size(15.dp).clip(RoundedCornerShape(50))
    .background(if(r==2&&c in 1..4)Brush.radialGradient(listOf(Color(0xFFFF5C63),Color(0xFF8A102B)))else Brush.radialGradient(listOf(Color(0xFF0B1028),Color(0xFF050916))))
    .border(1.dp,Color(0xFF4D8FFF),RoundedCornerShape(50)))}}}
  }
  else -> Column(verticalArrangement=Arrangement.spacedBy(3.dp)){
   repeat(2){Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){repeat(2){c->Box(Modifier.size(37.dp).clip(RoundedCornerShape(7.dp))
    .background(Color(0xFF10152B)).border(1.dp,accent.copy(alpha=.8f),RoundedCornerShape(7.dp)),contentAlignment=Alignment.Center){
     Text(if((it+c)%2==0)"✕" else "○",color=if(c==0)Color(0xFFB56CFF)else Color(0xFF36DFFF),fontSize=26.sp,fontWeight=FontWeight.Bold)
    }}}}
  }
 }
}

private data class HubItem(val title: String, val subtitle: String, val mark: String, val color: Color, val action: () -> Unit)

@Composable
private fun LocalMultiplayerHub(onSelect:(HubPage)->Unit){
 val games=listOf("Chess" to HubPage.CHESS,"Checkers" to HubPage.CHECKERS,"Backgammon" to HubPage.BACKGAMMON,"Connect Four" to HubPage.CONNECT_FOUR,"Tic Tac Toe" to HubPage.TIC_TAC_TOE)
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("PLAY TOGETHER",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Black)
  Text("Choose a game, then use its Wi-Fi / Hotspot or Bluetooth connection panel. Internet is not required.",color=Color(0xFF9BAAC1),fontSize=13.sp)
  games.forEachIndexed{index,item->
   Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(Color(0xCC241448),Color(0xCC101827),Color(0xCC082D38)))).border(1.dp,Color(0x667D9EFF),RoundedCornerShape(20.dp)).clickable{onSelect(item.second)}.padding(18.dp),verticalAlignment=Alignment.CenterVertically){
    Text(listOf("♚","●","⚄","●","✕")[index],color=Color(0xFFB78CFF),fontSize=32.sp)
    Text(item.first,Modifier.weight(1f).padding(start=14.dp),color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold)
    Text("CONNECT  ›",color=Color(0xFF70E8DF),fontSize=10.sp,fontWeight=FontWeight.Bold)
   }
  }
 }
}

@Composable
private fun GameFrame(title:String,onBack:()->Unit,content: @Composable () -> Unit){
 val context = LocalContext.current
 DisposableEffect(Unit) { onDispose { setMultiplayerImmersive(context, false) } }
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101827),Night,Color(0xFF020306))))){
  Row(Modifier.fillMaxWidth().padding(horizontal=13.dp,vertical=10.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xAA141C29)).border(1.dp,Color(0x337DE8E0),RoundedCornerShape(18.dp)).padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
   Text("‹",color=Accent,fontSize=30.sp,modifier=Modifier.clickable{onBack()}.padding(end=14.dp));Text(title,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
  }
  Box(Modifier.fillMaxSize()){content()}
 }
}

@Composable
private fun TicTacToeGame() {
    var cells by remember { mutableStateOf(List(9) { "" }) }
    var turn by remember { mutableStateOf("X") }
    var vsBot by remember { mutableStateOf(true) }
    var bluetoothRole by remember { mutableIntStateOf(0) }
    var incomingState by remember { mutableStateOf("") }
    val lines = listOf(listOf(0,1,2),listOf(3,4,5),listOf(6,7,8),listOf(0,3,6),listOf(1,4,7),listOf(2,5,8),listOf(0,4,8),listOf(2,4,6))
    fun winnerOf(b: List<String>): String? = lines.firstNotNullOfOrNull { line -> if (b[line[0]].isNotEmpty() && line.all { b[it] == b[line[0]] }) b[line[0]] else null }
    DisposableEffect(Unit) {
        BluetoothMusicSync.setGameListener { incomingState = it }
        onDispose { BluetoothMusicSync.setGameListener(null) }
    }
    LaunchedEffect(incomingState) {
        if (incomingState.isNotBlank()) runCatching {
            val j = org.json.JSONObject(incomingState)
            if (j.optString("type") == "game_ttt_state") {
                val encoded = j.getString("cells")
                require(encoded.length == 9)
                cells = encoded.map { if (it == '-') "" else it.toString() }
                turn = j.getString("turn")
            }
        }
    }
    fun publish() {
        if (bluetoothRole != 0) {
            val encoded = cells.joinToString("") { if (it.isEmpty()) "-" else it }
            BluetoothMusicSync.sendGame(org.json.JSONObject().put("type","game_ttt_state")
                .put("cells",encoded).put("turn",turn).toString())
        }
    }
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
        if (i !in 0..8 || cells[i].isNotEmpty() || winnerOf(cells)!=null || cells.all { it.isNotEmpty() }) return
        val mark = if (vsBot || bluetoothRole == 1) "X" else if (bluetoothRole == 2) "O" else turn
        if (vsBot && mark != "X") return
        if (bluetoothRole == 1 && (mark != "X" || turn != "X")) return
        if (bluetoothRole == 2 && (mark != "O" || turn != "O")) return
        cells=cells.toMutableList().also { it[i]=mark }
        turn=if(mark=="X") "O" else "X"
        if(vsBot && winnerOf(cells)==null && cells.any { it.isEmpty() }) {
            val move=bestMove(cells)
            if(move>=0) cells=cells.toMutableList().also { it[move]="O" }
            turn="X"
        }
        publish()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Top) {
        Text(winner?.let { if(it=="O" && vsBot) "AI wins this round" else "Player $it wins!" } ?: if(cells.all { it.isNotEmpty() }) "Draw game" else if(vsBot) "Your turn" else "Player $turn's turn",
            color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=vsBot && bluetoothRole==0,onClick={bluetoothRole=0;vsBot=true;cells=List(9){""};turn="X"},label={Text("Vs AI")})
            FilterChip(selected=!vsBot && bluetoothRole==0,onClick={bluetoothRole=0;vsBot=false;cells=List(9){""};turn="X"},label={Text("2 Players")})
        }
        BluetoothGamePanel(onConnected={publish()}) { role -> bluetoothRole=role;vsBot=false;cells=List(9){""};turn="X" }
        LazyVerticalGrid(columns=GridCells.Fixed(3),modifier=Modifier.fillMaxWidth().aspectRatio(1f),userScrollEnabled=false,
            verticalArrangement=Arrangement.spacedBy(9.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            items(9) { i ->
                val myTurn = bluetoothRole==0 || (bluetoothRole==1 && turn=="X") || (bluetoothRole==2 && turn=="O")
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xCC1D2A39),Color(0xCC0A1019))))
                    .border(1.dp,Color(0x447CE8E0),RoundedCornerShape(18.dp))
                    .clickable(enabled=cells[i].isEmpty() && winner==null && cells.any { it.isEmpty() } && (!vsBot || turn=="X") && myTurn){play(i)},
                    contentAlignment=Alignment.Center) {
                    if(cells[i].isNotEmpty()) Text(cells[i],color=if(cells[i]=="X") Accent else Color(0xFFFFB86B),fontSize=43.sp,fontWeight=FontWeight.Black)
                    else Box(Modifier.fillMaxSize(.18f).clip(RoundedCornerShape(50)).background(Color(0x337CE8E0)))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick={cells=List(9){""};turn="X";publish()},colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF426A9D))){Text("New round")}
        Text(if(bluetoothRole!=0) "Bluetooth / local Wi-Fi match • Host = X • Joined phone = O" else if(vsBot) "Perfect-play minimax opponent • offline" else "Two players • same device",
            color=Color(0xFF8998BA),modifier=Modifier.padding(top=12.dp))
    }
}

@Composable
private fun ConnectFourGame() {
    var cells by remember { mutableStateOf(List(42) { 0 }) }
    var turn by remember { mutableIntStateOf(1) }
    var vsBot by remember { mutableStateOf(true) }
    var bluetoothRole by remember { mutableIntStateOf(0) }
    var incomingState by remember { mutableStateOf("") }
    fun rowFor(b: List<Int>, col: Int) = (5 downTo 0).firstOrNull { b[it*7+col]==0 }
    fun won(b: List<Int>, p: Int): Boolean {
        for(r in 0..5) for(col in 0..6) if(b[r*7+col]==p)
            for((dr,dc) in listOf(0 to 1,1 to 0,1 to 1,1 to -1))
                if((1..3).all { k -> val rr=r+dr*k;val cc=col+dc*k;rr in 0..5&&cc in 0..6&&b[rr*7+cc]==p }) return true
        return false
    }
    DisposableEffect(Unit) {
        BluetoothMusicSync.setGameListener { incomingState = it }
        onDispose { BluetoothMusicSync.setGameListener(null) }
    }
    LaunchedEffect(incomingState) {
        if (incomingState.isNotBlank()) runCatching {
            val j=org.json.JSONObject(incomingState)
            if(j.optString("type")=="game_connect4_state") {
                val encoded=j.getString("board")
                require(encoded.length==42)
                cells=encoded.map { it.digitToInt() }
                turn=j.getInt("turn")
            }
        }
    }
    fun publish() {
        if(bluetoothRole!=0) BluetoothMusicSync.sendGame(org.json.JSONObject()
            .put("type","game_connect4_state").put("board",cells.joinToString(""))
            .put("turn",turn).toString())
    }
    fun heuristic(b: List<Int>): Int {
        var score=0
        for(r in 0..5) for(col in 0..6) for((dr,dc) in listOf(0 to 1,1 to 0,1 to 1,1 to -1)) {
            val rr=r+3*dr;val cc=col+3*dc
            if(rr !in 0..5||cc !in 0..6) continue
            val line=(0..3).map { b[(r+it*dr)*7+col+it*dc] }
            val ai=line.count { it==2 };val human=line.count { it==1 }
            if(human==0) score += when(ai){4->10000;3->90;2->12;else->0}
            if(ai==0) score -= when(human){4->10000;3->110;2->14;else->0}
        }
        for(r in 0..5) if(b[r*7+3]==2) score+=5
        return score
    }
    fun chooseBot(b: List<Int>): Int {
        val options=(0..6).filter { rowFor(b,it)!=null }
        options.firstOrNull { col -> val row=rowFor(b,col)!!;won(b.toMutableList().also { it[row*7+col]=2 },2) }?.let{return it}
        options.firstOrNull { col -> val row=rowFor(b,col)!!;won(b.toMutableList().also { it[row*7+col]=1 },1) }?.let{return it}
        fun search(board: List<Int>,depth:Int,alpha0:Int,beta0:Int,maximizing:Boolean):Int {
            if(won(board,2)) return 100000+depth
            if(won(board,1)) return -100000-depth
            if(depth==0||board.none { it==0 }) return heuristic(board)
            var alpha=alpha0;var beta=beta0
            val cols=(0..6).filter { rowFor(board,it)!=null }.sortedBy { kotlin.math.abs(it-3) }
            if(maximizing) {
                var value=Int.MIN_VALUE
                for(col in cols){val row=rowFor(board,col)!!;val next=board.toMutableList().also{it[row*7+col]=2}
                    value=maxOf(value,search(next,depth-1,alpha,beta,false));alpha=maxOf(alpha,value);if(alpha>=beta)break}
                return value
            } else {
                var value=Int.MAX_VALUE
                for(col in cols){val row=rowFor(board,col)!!;val next=board.toMutableList().also{it[row*7+col]=1}
                    value=minOf(value,search(next,depth-1,alpha,beta,true));beta=minOf(beta,value);if(alpha>=beta)break}
                return value
            }
        }
        return options.maxByOrNull { col ->
            val row=rowFor(b,col)!!
            search(b.toMutableList().also{it[row*7+col]=2},5,Int.MIN_VALUE,Int.MAX_VALUE,false)
        } ?: 3
    }
    fun drop(col:Int) {
        if(won(cells,1)||won(cells,2)||turn!=1&&vsBot)return
        if(bluetoothRole==1&&turn!=1||bluetoothRole==2&&turn!=2)return
        val row=rowFor(cells,col)?:return
        cells=cells.toMutableList().also{it[row*7+col]=turn}
        if(vsBot && !won(cells,1) && cells.any{it==0}) {
            turn=2
            val aiCol=chooseBot(cells);val aiRow=rowFor(cells,aiCol)
            if(aiRow!=null) cells=cells.toMutableList().also{it[aiRow*7+aiCol]=2}
            turn=1
        } else turn=if(turn==1)2 else 1
        publish()
    }
    val winner=when { won(cells,1)->1;won(cells,2)->2;else->0 }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Top) {
        Text(when {winner!=0->if(winner==2&&vsBot) "AI wins this round" else "Player $winner wins!";cells.none{it==0}->"Draw game";else->if(vsBot)"Your turn" else "Player $turn's turn"},
            color=Color.White,fontSize=21.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=vsBot&&bluetoothRole==0,onClick={bluetoothRole=0;vsBot=true;cells=List(42){0};turn=1},label={Text("Vs AI")})
            FilterChip(selected=!vsBot&&bluetoothRole==0,onClick={bluetoothRole=0;vsBot=false;cells=List(42){0};turn=1},label={Text("2 Players")})
        }
        BluetoothGamePanel(onConnected={publish()}) { role -> bluetoothRole=role;vsBot=false;cells=List(42){0};turn=1 }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(Color(0xFF315D9C),Color(0xFF18335E),Color(0xFF0B172D)))).border(1.dp,Color(0x6678BFFF),RoundedCornerShape(18.dp)).padding(7.dp),
            verticalArrangement=Arrangement.spacedBy(5.dp)) {
            for(r in 0..5) Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                for(col in 0..6) {
                    val value=cells[r*7+col]
                    val myTurn=bluetoothRole==0||(bluetoothRole==1&&turn==1)||(bluetoothRole==2&&turn==2)
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(RoundedCornerShape(50))
                        .background(Brush.verticalGradient(if(value==0)listOf(Color(0xFF18304F),Color(0xFF0B1C35))else if(value==1)listOf(Color(0xFFFFF0A5),Color(0xFFFFC857),Color(0xFFB36B24))else listOf(Color(0xFFFFB0B0),Color(0xFFE34D68),Color(0xFF7C183B))))
                        .border(1.dp,if(value==0)Color(0x335C8CC8)else Color(0x99FFFFFF),RoundedCornerShape(50))
                        .clickable(enabled=winner==0&&cells.any{it==0}&&(!vsBot||turn==1)&&myTurn){drop(col)})
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick={cells=List(42){0};turn=1;publish()},colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF426A9D))){Text("New game")}
        Text(if(bluetoothRole!=0)"Bluetooth / local Wi-Fi match • Host = yellow • Joined phone = red" else if(vsBot)"Offline tactical AI • alpha-beta search" else "Two players • same device",
            color=Color(0xFF8998BA),modifier=Modifier.padding(top=10.dp))
    }
}

@Composable
private fun LocalMusicPlayer() {
    val context=LocalContext.current
    val adapter=remember{BluetoothAdapter.getDefaultAdapter()}
    var btStatus by remember{mutableStateOf("Not connected")}
    var pairedDevices by remember{mutableStateOf(emptyList<BluetoothDevice>())}
    var showBtDevices by remember{mutableStateOf(false)}
    var incomingBt by remember{mutableStateOf("")}
    val btPermissions=if(Build.VERSION.SDK_INT>=31) arrayOf(Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN) else emptyArray()
    val btPermissionLauncher=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){result->
        if(result.values.all{it}) pairedDevices=runCatching{adapter?.bondedDevices?.toList()?: emptyList()}.getOrDefault(emptyList())
        else btStatus="Bluetooth permission was not granted"
    }
    fun requestBluetooth(){
        if(adapter==null){btStatus="This device has no Bluetooth adapter";return}
        if(Build.VERSION.SDK_INT>=31&&btPermissions.any{context.checkSelfPermission(it)!=android.content.pm.PackageManager.PERMISSION_GRANTED}) btPermissionLauncher.launch(btPermissions)
        else pairedDevices=runCatching{adapter.bondedDevices.toList()}.getOrDefault(emptyList())
    }
    DisposableEffect(Unit){
        BluetoothMusicSync.setCommandListener{incomingBt=it}
        onDispose{BluetoothMusicSync.setCommandListener { }}
    }
    val prefs=remember{context.getSharedPreferences("elite_music",0)}
    val tracks=remember{mutableStateListOf<Uri>().also{list->
        runCatching{val arr=org.json.JSONArray(prefs.getString("playlist_json","[]")?:"[]");for(i in 0 until arr.length())list.add(Uri.parse(arr.getString(i)))}
    }}
    var index by remember{mutableIntStateOf(prefs.getInt("track_index",0).coerceAtLeast(0))}
    var player by remember{mutableStateOf<MediaPlayer?>(null)}
    var playing by remember{mutableStateOf(false)}
    var loading by remember{mutableStateOf(false)}
    var duration by remember{mutableIntStateOf(0)}
    var position by remember{mutableIntStateOf(0)}
    var dragging by remember{mutableStateOf(false)}
    var shuffle by remember{mutableStateOf(false)}
    var repeat by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    val current=tracks.getOrNull(index)
    val title=remember(current){current?.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')?:"Your music library"}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
        if(uris.isNotEmpty()){
            player?.release();player=null;playing=false;loading=false;tracks.clear()
            uris.forEach{uri->runCatching{context.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)};tracks.add(uri)}
            index=0;position=0;duration=0;error=null
            val arr=org.json.JSONArray();tracks.forEach{arr.put(it.toString())}
            prefs.edit().putString("playlist_json",arr.toString()).putInt("track_index",0).apply()
        }
    }
    fun savePlaylist(){val arr=org.json.JSONArray();tracks.forEach{arr.put(it.toString())};prefs.edit().putString("playlist_json",arr.toString()).putInt("track_index",index).apply()}
    fun playIndex(target:Int,autoplay:Boolean=true,broadcast:Boolean=true,startAt:Long=0L){
        if(tracks.isEmpty())return
        val safe=((target%tracks.size)+tracks.size)%tracks.size
        index=safe;savePlaylist();player?.release();player=null;playing=false;loading=true;position=0;duration=0;error=null
        val synchronizedStart=if(broadcast) System.currentTimeMillis()+1800L else startAt
        if(broadcast) BluetoothMusicSync.send(org.json.JSONObject().put("type","play").put("index",safe).put("position",0).put("startAt",synchronizedStart).toString())
        try{
            val p=MediaPlayer();player=p;p.setDataSource(context,tracks[safe])
            p.setOnPreparedListener{mp->duration=mp.duration.coerceAtLeast(0);loading=false;if(autoplay){if(synchronizedStart>0L){val wait=(synchronizedStart-System.currentTimeMillis()).coerceAtLeast(0L);Handler(Looper.getMainLooper()).postDelayed({if(player===mp){runCatching{mp.start();playing=true}}},wait)}else{mp.start();playing=true}}}
            p.setOnCompletionListener{if(repeat)playIndex(index,true) else if(index<tracks.lastIndex)playIndex(index+1,true) else playing=false}
            p.setOnErrorListener{_,_,_->loading=false;playing=false;error="This audio format could not be played.";true}
            p.prepareAsync()
        }catch(_:Exception){loading=false;error="Could not open this track."}
    }
    LaunchedEffect(incomingBt){
        if(incomingBt.isNotBlank()) runCatching {
            val cmd=org.json.JSONObject(incomingBt)
            when(cmd.optString("type")){
                "play" -> playIndex(cmd.optInt("index",0),true,false,cmd.optLong("startAt",0L))
                "pause" -> {player?.pause();playing=false}
                "resume" -> {player?.start();playing=true}
                "seek" -> {val pos=cmd.optInt("position",0);player?.seekTo(pos);position=pos}
            }
        }
    }
    LaunchedEffect(player,playing){while(player!=null&&playing){if(!dragging)position=runCatching{player?.currentPosition?:0}.getOrDefault(0);delay(400)}}
    DisposableEffect(Unit){onDispose{player?.release();player=null}}
    fun fmt(ms:Int):String{val sec=ms.coerceAtLeast(0)/1000;return "%d:%02d".format(sec/60,sec%60)}
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101827),Night,Color(0xFF020306)))).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(Color(0xCC182A32),Color(0xAA151A2A),Color(0xAA171323)))).padding(18.dp),
            horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF167F83),Color(0xFF3153A0),Color(0xFF6741A0)))).padding(1.dp),
                contentAlignment=Alignment.Center){
                Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(27.dp)).background(Color(0x33202C48)),contentAlignment=Alignment.Center){
                    Text("♫",color=Color.White,fontSize=88.sp,fontWeight=FontWeight.Light)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("ELITE SOUND",color=Color(0xFF65E8E0),fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp)
            Spacer(Modifier.height(8.dp))
            Text(title,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold,maxLines=2)
            Text(when{loading->"PREPARING AUDIO…";playing->"NOW PLAYING";current!=null->"READY TO PLAY";else->"YOUR PERSONAL LIBRARY"},
                color=Color(0xFF9AABC8),fontSize=10.sp,letterSpacing=1.5.sp,modifier=Modifier.padding(top=6.dp))
            Spacer(Modifier.height(18.dp))
            Slider(value=if(duration>0)position.toFloat().coerceIn(0f,duration.toFloat()) else 0f,
                onValueChange={dragging=true;position=it.toInt()},onValueChangeFinished={runCatching{player?.seekTo(position)};BluetoothMusicSync.send(org.json.JSONObject().put("type","seek").put("position",position).toString());dragging=false},
                valueRange=0f..duration.coerceAtLeast(1).toFloat(),enabled=duration>0,
                colors=SliderDefaults.colors(thumbColor=Color(0xFF8EEAD3),activeTrackColor=Color(0xFF36BFC0),inactiveTrackColor=Color(0x557F9BB0)))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text(fmt(position),color=Color(0xFFB7C7DA),fontSize=11.sp);Text(fmt(duration),color=Color(0xFFB7C7DA),fontSize=11.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                TextButton(onClick={shuffle=!shuffle}){Text(if(shuffle)"SHUFFLE ON" else "SHUFFLE",color=if(shuffle)Color(0xFF8EEAD3) else Color(0xFF9AABC8),fontSize=9.sp)}
                Surface(onClick={if(tracks.size>1)playIndex(if(shuffle)kotlin.random.Random.nextInt(tracks.size) else index-1)},enabled=tracks.size>1,
                    shape=RoundedCornerShape(18.dp),color=Color(0x333FFFFFF)){Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Text("◀|",color=Color.White,fontSize=15.sp)}}
                Surface(onClick={if(player==null){if(current!=null)playIndex(index)}else if(playing){player?.pause();playing=false;BluetoothMusicSync.send("{\"type\":\"pause\"}")}else{player?.start();playing=true;BluetoothMusicSync.send("{\"type\":\"resume\"}")}},
                    enabled=current!=null&&!loading,shape=RoundedCornerShape(23.dp),color=Color(0xFF65E8E0),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0x88FFFFFF))){
                    Box(Modifier.size(62.dp),contentAlignment=Alignment.Center){Text(if(playing)"Ⅱ" else "▶",color=Color(0xFF102A30),fontSize=25.sp,fontWeight=FontWeight.Black)}
                }
                Surface(onClick={if(tracks.size>1)playIndex(if(shuffle)kotlin.random.Random.nextInt(tracks.size) else index+1)},enabled=tracks.size>1,
                    shape=RoundedCornerShape(18.dp),color=Color(0x333FFFFFF)){Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Text("|▶",color=Color.White,fontSize=15.sp)}}
                TextButton(onClick={repeat=!repeat}){Text(if(repeat)"REPEAT ON" else "REPEAT",color=if(repeat)Color(0xFF8EEAD3) else Color(0xFF9AABC8),fontSize=9.sp)}
            }
            Spacer(Modifier.height(15.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                OutlinedButton(onClick={picker.launch(arrayOf("audio/*"))},modifier=Modifier.weight(1f),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0x6679DCC7)),shape=RoundedCornerShape(15.dp)){
                    Text(if(tracks.isEmpty())"Add music" else "Edit playlist",color=Color.White)
                }
                OutlinedButton(onClick={player?.let{runCatching{it.pause();it.seekTo(0)};playing=false;position=0}},enabled=player!=null,
                    shape=RoundedCornerShape(15.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0x44FFFFFF))){Text("Reset",color=Color.White)}
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xAA111722)).padding(12.dp)){
            Text("BLUETOOTH MUSIC SYNC",color=Color(0xFF8EEAD3),fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)
            Text(btStatus,color=Color(0xFFB7C7DA),fontSize=11.sp,modifier=Modifier.padding(top=4.dp,bottom=8.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedButton(onClick={requestBluetooth();if(adapter!=null&&(Build.VERSION.SDK_INT<31||btPermissions.all{context.checkSelfPermission(it)==android.content.pm.PackageManager.PERMISSION_GRANTED}))BluetoothMusicSync.host(adapter){btStatus=it}},modifier=Modifier.weight(1f)){Text("Host session",color=Color.White,fontSize=11.sp)}
                OutlinedButton(onClick={requestBluetooth();showBtDevices=true},modifier=Modifier.weight(1f)){Text("Connect device",color=Color.White,fontSize=11.sp)}
            }
            Text("Both phones must be paired and use the same playlist order. Bluetooth syncs controls, not audio files.",color=Color(0xFF8195AE),fontSize=9.sp,modifier=Modifier.padding(top=7.dp))
        }
        if(showBtDevices){
            AlertDialog(onDismissRequest={showBtDevices=false},title={Text("Paired devices")},
                text={Column{if(pairedDevices.isEmpty())Text("No paired devices. Pair the phones in Android Bluetooth settings, then return here.") else pairedDevices.forEach{device->
                    TextButton(onClick={if(adapter!=null){BluetoothMusicSync.connect(device){btStatus=it};btStatus="Connecting to "+(device.name?: "device")};showBtDevices=false}){Text(device.name?:device.address)}
                }}},
                confirmButton={TextButton(onClick={showBtDevices=false}){Text("Close")}},
                dismissButton={TextButton(onClick={context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))}){Text("Bluetooth settings")}})
        }
        if(tracks.isNotEmpty()){
            Spacer(Modifier.height(12.dp))
            Text("${tracks.size} TRACKS IN YOUR PLAYLIST",color=Color(0xFF8CA4BD),fontSize=10.sp,letterSpacing=1.4.sp)
            Spacer(Modifier.height(6.dp))
            Column(Modifier.fillMaxWidth().heightIn(max=120.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x332D4560)).padding(8.dp)){
                tracks.forEachIndexed{i,uri->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable{playIndex(i)}.padding(9.dp),verticalAlignment=Alignment.CenterVertically){
                        Text(if(i==index)"♫" else "♪",color=if(i==index)Color(0xFF8EEAD3) else Color(0xFF9AABC8),fontSize=17.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')?:"Audio ${i+1}",
                            color=if(i==index)Color.White else Color(0xFFB6C5D8),fontSize=12.sp,maxLines=1)
                    }
                }
            }
        }
        error?.let{Text(it,color=Color(0xFFFF9999),modifier=Modifier.padding(top=10.dp))}
        Text("Private by design • only tracks you select are accessed",color=Color(0xFF8195AE),fontSize=10.sp,modifier=Modifier.padding(top=14.dp))
    }
}
