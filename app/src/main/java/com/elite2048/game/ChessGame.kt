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

private data class CP(val side:Int,val kind:Char)
private data class CM(val from:Int,val to:Int,val promotion:Char='Q',val ep:Boolean=false,val castle:Boolean=false)
private data class CS(val b:List<CP?>,val turn:Int,val wk:Boolean=true,val wq:Boolean=true,val bk:Boolean=true,val bq:Boolean=true,val ep:Int=-1)
private fun chessStart():CS {
 val a=MutableList<CP?>(64){null}
 val back="RNBQKBNR"
 for(c in 0..7){a[c]=CP(2,back[c]);a[8+c]=CP(2,'P');a[48+c]=CP(1,'P');a[56+c]=CP(1,back[c])}
 return CS(a,1)
}
private fun chessAttacked(s:CS,sq:Int,by:Int):Boolean {
 val r=sq/8;val c=sq%8;val b=s.b
 val pr=r+(if(by==1)1 else -1)
 for(dc in listOf(-1,1)) if(pr in 0..7&&c+dc in 0..7&&b[pr*8+c+dc]==CP(by,'P'))return true
 for((dr,dc) in listOf(-2 to -1,-2 to 1,-1 to -2,-1 to 2,1 to -2,1 to 2,2 to -1,2 to 1))
  if(r+dr in 0..7&&c+dc in 0..7&&b[(r+dr)*8+c+dc]==CP(by,'N'))return true
 for((dr,dc) in listOf(-1 to -1,-1 to 0,-1 to 1,0 to -1,0 to 1,1 to -1,1 to 0,1 to 1))
  if(r+dr in 0..7&&c+dc in 0..7&&b[(r+dr)*8+c+dc]==CP(by,'K'))return true
 for((dr,dc) in listOf(-1 to 0,1 to 0,0 to -1,0 to 1,-1 to -1,-1 to 1,1 to -1,1 to 1)){
  var rr=r+dr;var cc=c+dc;var first=true
  while(rr in 0..7&&cc in 0..7){val p=b[rr*8+cc]
   if(p!=null){if(p.side==by&&(p.kind=='Q'||(first&&p.kind=='K')||(dr==0||dc==0)&&p.kind=='R'||(dr!=0&&dc!=0)&&p.kind=='B'))return true;break}
   first=false;rr+=dr;cc+=dc
  }
 }
 return false
}
private fun chessKing(s:CS,side:Int)=s.b.indexOfFirst{it==CP(side,'K')}
private fun chessCheck(s:CS,side:Int):Boolean {val k=chessKing(s,side);return k<0||chessAttacked(s,k,3-side)}
private fun chessApply(s:CS,m:CM):CS {
 val b=s.b.toMutableList();val p=b[m.from]?:return s
 b[m.from]=null
 if(m.ep)b[m.to+(if(p.side==1)8 else -8)]=null
 if(m.castle){if(m.to%8==6){val rr=m.from/8*8+7;b[rr]=null;b[m.from/8*8+5]=CP(p.side,'R')}else{val rr=m.from/8*8;b[rr]=null;b[m.from/8*8+3]=CP(p.side,'R')}}
 b[m.to]=if(p.kind=='P'&&(m.to/8==0||m.to/8==7))CP(p.side,m.promotion) else p
 var wk=s.wk;var wq=s.wq;var bk=s.bk;var bq=s.bq
 if(p.kind=='K'){if(p.side==1){wk=false;wq=false}else{bk=false;bq=false}}
 if(m.from==63||m.to==63)wk=false;if(m.from==56||m.to==56)wq=false
 if(m.from==7||m.to==7)bk=false;if(m.from==0||m.to==0)bq=false
 val ep=if(p.kind=='P'&&kotlin.math.abs(m.to-m.from)==16)(m.to+m.from)/2 else -1
 return CS(b,3-p.side,wk,wq,bk,bq,ep)
}
private fun chessPseudo(s:CS,from:Int):List<CM>{
 val p=s.b[from]?:return emptyList();val r=from/8;val c=from%8;val out=mutableListOf<CM>()
 fun add(rr:Int,cc:Int){if(rr !in 0..7||cc !in 0..7)return;val to=rr*8+cc;val q=s.b[to];if(q==null||q.side!=p.side)out.add(CM(from,to))}
 when(p.kind){
 'P'->{val d=if(p.side==1)-1 else 1;val nr=r+d
  if(nr in 0..7&&s.b[nr*8+c]==null){out.add(CM(from,nr*8+c));if(r==(if(p.side==1)6 else 1)&&s.b[(r+2*d)*8+c]==null)out.add(CM(from,(r+2*d)*8+c))}
  for(dc in listOf(-1,1)){val cc=c+dc;if(nr in 0..7&&cc in 0..7){val to=nr*8+cc;if(s.b[to]?.side==3-p.side)out.add(CM(from,to)) else if(to==s.ep)out.add(CM(from,to,ep=true))}}
 }
 'N'->for((dr,dc) in listOf(-2 to -1,-2 to 1,-1 to -2,-1 to 2,1 to -2,1 to 2,2 to -1,2 to 1))add(r+dr,c+dc)
 'B','R','Q'->{val dirs=when(p.kind){'B'->listOf(-1 to -1,-1 to 1,1 to -1,1 to 1);'R'->listOf(-1 to 0,1 to 0,0 to -1,0 to 1);else->listOf(-1 to -1,-1 to 1,1 to -1,1 to 1,-1 to 0,1 to 0,0 to -1,0 to 1)}
  for((dr,dc) in dirs){var rr=r+dr;var cc=c+dc;while(rr in 0..7&&cc in 0..7){val to=rr*8+cc;val q=s.b[to];if(q==null)out.add(CM(from,to))else{if(q.side!=p.side)out.add(CM(from,to));break};rr+=dr;cc+=dc}}
 }
 'K'->{for(dr in -1..1)for(dc in -1..1)if(dr!=0||dc!=0)add(r+dr,c+dc)
  if(p.side==1&&from==60&&!chessCheck(s,1)){
   if(s.wk&&s.b[61]==null&&s.b[62]==null&&s.b[63]==CP(1,'R')&&!chessAttacked(s,61,2)&&!chessAttacked(s,62,2))out.add(CM(60,62,castle=true))
   if(s.wq&&s.b[59]==null&&s.b[58]==null&&s.b[57]==null&&s.b[56]==CP(1,'R')&&!chessAttacked(s,59,2)&&!chessAttacked(s,58,2))out.add(CM(60,58,castle=true))
  }
  if(p.side==2&&from==4&&!chessCheck(s,2)){
   if(s.bk&&s.b[5]==null&&s.b[6]==null&&s.b[7]==CP(2,'R')&&!chessAttacked(s,5,1)&&!chessAttacked(s,6,1))out.add(CM(4,6,castle=true))
   if(s.bq&&s.b[3]==null&&s.b[2]==null&&s.b[1]==null&&s.b[0]==CP(2,'R')&&!chessAttacked(s,3,1)&&!chessAttacked(s,2,1))out.add(CM(4,2,castle=true))
  }
 }
 }
 return out
}
private fun chessLegal(s:CS,side:Int=s.turn):List<CM> = s.b.indices.filter{s.b[it]?.side==side}.flatMap{chessPseudo(s,it)}.filter{!chessCheck(chessApply(s,it),side)}
private fun chessEval(s:CS):Int {val v=mapOf('P' to 100,'N' to 320,'B' to 335,'R' to 500,'Q' to 900,'K' to 20000);return s.b.sumOf{p->if(p==null)0 else (v[p.kind]?:0)*(if(p.side==2)1 else -1)}}
private fun chessBot(s:CS):CM? {
 val moves=chessLegal(s,2);if(moves.isEmpty())return null
 fun score(st:CS,depth:Int,alpha0:Int,beta0:Int):Int{
  val ms=chessLegal(st)
  if(ms.isEmpty())return if(chessCheck(st,st.turn)){if(st.turn==2)-30000-depth else 30000+depth}else 0
  if(depth==0)return chessEval(st)
  var a=alpha0;var b=beta0
  if(st.turn==2){var best=Int.MIN_VALUE;for(m in ms){best=maxOf(best,score(chessApply(st,m),depth-1,a,b));a=maxOf(a,best);if(a>=b)break};return best}
  var best=Int.MAX_VALUE;for(m in ms){best=minOf(best,score(chessApply(st,m),depth-1,a,b));b=minOf(b,best);if(a>=b)break};return best
 }
 return moves.maxByOrNull{score(chessApply(s,it),1,Int.MIN_VALUE,Int.MAX_VALUE)}
}
private fun chessName(p:CP?):String=when(p?.kind){'K'->"♚";'Q'->"♛";'R'->"♜";'B'->"♝";'N'->"♞";'P'->"♟";else->""}

private fun chessToJson(s:CS):String {
 val board=s.b.joinToString("") { p -> if(p==null) ".." else "${p.side}${p.kind}" }
 return JSONObject().put("type","game_chess_state").put("board",board).put("turn",s.turn)
  .put("wk",s.wk).put("wq",s.wq).put("bk",s.bk).put("bq",s.bq).put("ep",s.ep).toString()
}
private fun chessFromJson(raw:String):CS? = runCatching {
 val j=JSONObject(raw); val b=j.getString("board")
 require(b.length==128)
 val pieces=(0 until 64).map { i -> val v=b.substring(i*2,i*2+2); if(v=="..") null else CP(v[0].digitToInt(),v[1]) }
 CS(pieces,j.getInt("turn"),j.optBoolean("wk"),j.optBoolean("wq"),j.optBoolean("bk"),j.optBoolean("bq"),j.optInt("ep",-1))
}.getOrNull()

@Composable
internal fun ChessGame(){
 var state by remember{mutableStateOf(chessStart())};var selected by remember{mutableIntStateOf(-1)}
 var vsAi by remember{mutableStateOf(true)};var busy by remember{mutableStateOf(false)}
 var bluetoothRole by remember{mutableIntStateOf(0)}
 var incomingState by remember{mutableStateOf("")}
 DisposableEffect(Unit) {
  BluetoothMusicSync.setGameListener { incomingState = it }
  onDispose { BluetoothMusicSync.setGameListener(null) }
 }
 LaunchedEffect(incomingState) {
  if(incomingState.isNotBlank()) chessFromJson(incomingState)?.let { remote ->
   if(remote.turn != state.turn) { state=remote; selected=-1; busy=false }
  }
 }
 val legal=remember(state){chessLegal(state)}
 val targets=legal.filter{it.from==selected}
 val terminal=legal.isEmpty()
 val status=when{terminal&&chessCheck(state,state.turn)->if(state.turn==1)"Checkmate — AI wins" else "Checkmate — White wins";terminal->"Stalemate — draw";chessCheck(state,state.turn)->"Check!";state.turn==1->"White to move";else->"Black to move"}
 fun reset(){state=chessStart();selected=-1;busy=false}
 fun play(m:CM){state=chessApply(state,m);selected=-1;if(bluetoothRole!=0) BluetoothMusicSync.sendGame(chessToJson(state))}
 LaunchedEffect(state,vsAi,bluetoothRole){if(bluetoothRole==0&&vsAi&&state.turn==2&&chessLegal(state).isNotEmpty()){busy=true;delay(220);chessBot(state)?.let{play(it)};busy=false}}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Top){
  GameArtwork(1,"Chess")
  Text("CHESS",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Black,letterSpacing=3.sp)
  Text(if(busy)"AI is thinking…" else status,color=Color(0xFF9FB6D8),modifier=Modifier.padding(7.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(selected=vsAi&&bluetoothRole==0,onClick={bluetoothRole=0;vsAi=true;reset()},label={Text("Vs AI")});FilterChip(selected=!vsAi&&bluetoothRole==0,onClick={bluetoothRole=0;vsAi=false;reset()},label={Text("2 Players")});AssistChip(onClick={::reset},label={Text("New game")})}
  BluetoothGamePanel(onConnected={BluetoothMusicSync.sendGame(chessToJson(state))}) { role -> bluetoothRole=role;vsAi=false;selected=-1 }
  Spacer(Modifier.height(10.dp))
  Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF111722)).padding(4.dp)){
   for(r in 0..7)Row{for(c in 0..7){val i=r*8+c;val p=state.b[i];val target=targets.any{it.to==i}
    Box(Modifier.weight(1f).aspectRatio(1f).padding(1.dp).clip(RoundedCornerShape(4.dp))
     .background(when{selected==i->Color(0xFF438B9B);target->Color(0xFF557E67);(r+c)%2==0->Color(0xFFE7DDC8);else->Color(0xFF65748C)})
     .clickable(enabled=!busy&&!terminal&&(if(bluetoothRole==0) (!vsAi||state.turn==1) else state.turn==bluetoothRole)){val m=targets.firstOrNull{it.to==i};if(m!=null)play(m)else if(p?.side==state.turn)selected=i},
      contentAlignment=Alignment.Center){
      if(p!=null) Box(Modifier.fillMaxSize(.88f).clip(RoundedCornerShape(50))
       .background(Brush.verticalGradient(if(p.side==1)listOf(Color(0xFFFFFFFF),Color(0xFFE9E2D2),Color(0xFF9E927C))else listOf(Color(0xFF69788C),Color(0xFF252E3D),Color(0xFF090E18))))
       .border(1.dp,if(p.side==1)Color.White else Color(0xFF91A9C0),RoundedCornerShape(50)),contentAlignment=Alignment.Center){
        Text(chessName(p),fontSize=if(p.kind=='P')22.sp else 28.sp,color=if(p.side==1)Color(0xFF34302A)else Color(0xFFFFF5E5),fontWeight=FontWeight.Black)
      }
     }
   }}
  }
  Spacer(Modifier.height(10.dp))
  Text("Legal moves • check • checkmate • castling • en passant • queen promotion",color=Color(0xFF8293B5),fontSize=9.sp)
  Text(if(bluetoothRole!=0) "Bluetooth match • Host = White • Joined phone = Black" else "Offline tactical AI • standard chess rules",color=Color(0xFF8293B5),fontSize=9.sp)
 }
}
