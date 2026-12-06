package com.elite2048.game

import androidx.compose.foundation.background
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
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class BGState(val points:List<Int>,val barW:Int=0,val barB:Int=0,val offW:Int=0,val offB:Int=0,val turn:Int=1,val dice:List<Int> = emptyList())
private data class BGMove(val from:Int,val to:Int,val die:Int,val hit:Boolean=false)
private fun bgInitial()=BGState(List(24){i->when(i){0->2;11->5;16->3;18->5;23->-2;12->-5;7->-3;5->-5;else->0}})
private fun bgIsHome(s:BGState,side:Int)=if(side==1)(18..23).all{s.points[it]>=0}&&s.barW==0 else (0..5).all{s.points[it]<=0}&&s.barB==0
private fun bgMovesFor(s:BGState,side:Int,die:Int):List<BGMove>{
 val out=mutableListOf<BGMove>();val bar=if(side==1)s.barW else s.barB
 fun add(from:Int,to:Int){if(to !in 0..23)return;val v=s.points[to];if((side==1&&v < -1)||(side==2&&v>1))return;out.add(BGMove(from,to,die,if(side==1)v==-1 else v==1))}
 if(bar>0){add(-1,if(side==1)die-1 else 24-die);return out}
 for(i in 0..23)if((side==1&&s.points[i]>0)||(side==2&&s.points[i]<0)){
  val dest=if(side==1)i+die else i-die
  if(dest in 0..23)add(i,dest)
  else if(bgIsHome(s,side)){
   val exact=if(side==1)dest==24 else dest== -1
   val overshoot=if(side==1)dest>24&&(i+1..23).none{s.points[it]>0} else dest< -1&&(0 until i).none{s.points[it]<0}
   if(exact||overshoot)out.add(BGMove(i,if(side==1)24 else -2,die))
  }
 }
 return out
}
private fun bgMove(s:BGState,m:BGMove):BGState{
 val p=s.points.toMutableList();var bw=s.barW;var bb=s.barB;var ow=s.offW;var ob=s.offB
 val sign=if(s.turn==1)1 else -1
 if(m.from== -1){if(s.turn==1)bw-- else bb--}else p[m.from]-=sign
 if(m.to==24)ow++ else if(m.to== -2)ob++ else if(m.hit){if(s.turn==1){p[m.to]=1;bb++}else{p[m.to]= -1;bw++}}else p[m.to]+=sign
 return s.copy(points=p,barW=bw,barB=bb,offW=ow,offB=ob)
}
private fun bgAvailable(s:BGState):List<BGMove>{
 if(s.dice.isEmpty())return emptyList()
 fun sequences(st:BGState,remaining:List<Int>,path:List<BGMove>):List<List<BGMove>>{
  if(remaining.isEmpty())return listOf(path)
  val choices=remaining.indices.flatMap{idx->bgMovesFor(st,st.turn,remaining[idx]).map{idx to it}}
  if(choices.isEmpty())return listOf(path)
  return choices.flatMap{(idx,move)->
   sequences(bgMove(st,move),remaining.toMutableList().also{it.removeAt(idx)},path+move)
  }
 }
 val all=sequences(s,s.dice,emptyList())
 val maxUsed=all.maxOfOrNull{it.size}?:0
 val best=all.filter{it.size==maxUsed}
 if(maxUsed==1&&s.dice.size==2&&s.dice[0]!=s.dice[1]){
  val high=s.dice.maxOrNull()!!
  val highMoves=best.flatMap{it}.filter{it.die==high}
  if(highMoves.isNotEmpty())return highMoves.distinctBy{listOf(it.from,it.to,it.die)}
 }
 return best.mapNotNull{it.firstOrNull()}.distinctBy{listOf(it.from,it.to,it.die)}
}
private fun bgFinish(s:BGState,m:BGMove):BGState{
 val next=bgMove(s,m);val d=s.dice.toMutableList();d.remove(m.die);return next.copy(dice=d)
}
private fun bgRoll(s:BGState):BGState{val a=Random.nextInt(1,7);val b=Random.nextInt(1,7);return s.copy(dice=if(a==b)List(4){a}else listOf(maxOf(a,b),minOf(a,b)))}
private fun bgAI(s:BGState)=bgAvailable(s).maxByOrNull{(if(it.hit)100 else 0)+(if(it.to==24||it.to== -2)80 else 0)+if(it.from>=0)kotlin.math.abs(s.points[it.from]) else 0}

@Composable
internal fun BackgammonGame(){
 var s by remember{mutableStateOf(bgInitial())}
 var selected by remember{mutableIntStateOf(-9)}
 var ai by remember{mutableStateOf(true)}
 var thinking by remember{mutableStateOf(false)}
 var diceRollId by remember{mutableIntStateOf(0)}
 val diceRotation by animateFloatAsState(targetValue=diceRollId*360f,animationSpec=tween(560),label="dice-roll")
 var bluetoothRole by remember{mutableIntStateOf(0)}
 var incomingState by remember{mutableStateOf("")}
 val legal=remember(s){bgAvailable(s)}
 val targets=legal.filter{it.from==selected}

 DisposableEffect(Unit){
  BluetoothMusicSync.setGameListener{incomingState=it}
  onDispose{BluetoothMusicSync.setGameListener(null)}
 }
 LaunchedEffect(incomingState){
  if(incomingState.isNotBlank())runCatching{
   val j=org.json.JSONObject(incomingState)
   if(j.optString("type")=="game_backgammon_state"){
    val arr=j.getJSONArray("points")
    require(arr.length()==24)
    val points=(0 until 24).map{arr.getInt(it)}
    val diceArr=j.getJSONArray("dice")
    val dice=(0 until diceArr.length()).map{diceArr.getInt(it)}
    s=BGState(points,j.getInt("barW"),j.getInt("barB"),j.getInt("offW"),j.getInt("offB"),j.getInt("turn"),dice)
    selected= -9
   }
  }
 }
 fun publish(){
  if(bluetoothRole!=0){
   val points=org.json.JSONArray();s.points.forEach{points.put(it)}
   val dice=org.json.JSONArray();s.dice.forEach{dice.put(it)}
   BluetoothMusicSync.sendGame(org.json.JSONObject().put("type","game_backgammon_state")
    .put("points",points).put("barW",s.barW).put("barB",s.barB)
    .put("offW",s.offW).put("offB",s.offB).put("turn",s.turn).put("dice",dice).toString())
  }
 }
 fun finish(){s=s.copy(turn=3-s.turn,dice=emptyList());selected= -9;publish()}
 fun play(m:BGMove){
  if(s.offW>=15||s.offB>=15)return
  if(bluetoothRole!=0&&s.turn!=bluetoothRole)return
  s=bgFinish(s,m);selected= -9
  if(s.dice.isEmpty()||bgAvailable(s).isEmpty())finish() else publish()
 }
 fun roll(){
  if(s.offW>=15||s.offB>=15)return
  if(bluetoothRole!=0&&s.turn!=bluetoothRole)return
  if(s.dice.isEmpty()){diceRollId++;s=bgRoll(s);publish()}
 }
 LaunchedEffect(s.dice,s.turn,bluetoothRole,ai){
  if(s.dice.isNotEmpty() && legal.isEmpty() && (bluetoothRole==0 || s.turn==bluetoothRole)){
   delay(350)
   if(s.dice.isNotEmpty() && bgAvailable(s).isEmpty()) finish()
  }
 }
 LaunchedEffect(s,ai,bluetoothRole){
  if(bluetoothRole==0&&ai&&s.turn==2&&s.offB<15){
   if(s.dice.isEmpty()){delay(300);roll()}
   else if(legal.isNotEmpty()){thinking=true;delay(280);bgAI(s)?.let{play(it)};thinking=false}
   else finish()
  }
 }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Top){
  GameArtwork(3,"Backgammon")
  Text("BACKGAMMON",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp)
  Text(when{s.offW>=15->"You win!";s.offB>=15->"AI wins!";thinking->"AI is thinking…";s.dice.isEmpty()->if(s.turn==1)"Your turn — roll dice" else if(ai)"AI turn" else "Player 2 — roll dice";else->if(s.turn==1)"Your move" else if(ai)"AI is playing" else "Player 2's move"},color=Color(0xFF9FB6D8),modifier=Modifier.padding(6.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(selected=ai&&bluetoothRole==0,onClick={bluetoothRole=0;ai=true;s=bgInitial();selected= -9},label={Text("Vs AI")})
   FilterChip(selected=!ai&&bluetoothRole==0,onClick={bluetoothRole=0;ai=false;s=bgInitial();selected= -9},label={Text("2 Players")})
  }
  BluetoothGamePanel(onConnected={publish()}){role->bluetoothRole=role;ai=false;s=bgInitial();selected= -9}
  Spacer(Modifier.height(6.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
   Text("YOU "+s.offW+"/15",color=Color(0xFFF3D6A0))
   Text("BAR "+s.barW+" : "+s.barB,color=Color.White,modifier=Modifier.clickable(enabled=s.turn==1&&s.barW>0&&!thinking&&(bluetoothRole==0||bluetoothRole==1)){selected= -1}.padding(6.dp))
   Text("OPPONENT "+s.offB+"/15",color=Color(0xFFE5A5A5))
  }
  Spacer(Modifier.height(8.dp))
  Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(Color(0xFF263B49),Color(0xFF101722),Color(0xFF080D15)))).border(1.dp,Color(0x557CE8E0),RoundedCornerShape(18.dp)).padding(8.dp)){
   Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){for(i in 12..17)BgPoint(i,s.points[i],selected,legal,targets){idx->val move=targets.firstOrNull{it.to==idx};if(move!=null)play(move)else selected=idx}}
   Spacer(Modifier.height(5.dp))
   Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){for(i in 11 downTo 6)BgPoint(i,s.points[i],selected,legal,targets){idx->val move=targets.firstOrNull{it.to==idx};if(move!=null)play(move)else selected=idx}}
   Divider(color=Color(0xFFB88A5D),thickness=2.dp)
   Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){for(i in 0..5)BgPoint(i,s.points[i],selected,legal,targets){idx->val move=targets.firstOrNull{it.to==idx};if(move!=null)play(move)else selected=idx}}
   Spacer(Modifier.height(5.dp))
   Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){for(i in 23 downTo 18)BgPoint(i,s.points[i],selected,legal,targets){idx->val move=targets.firstOrNull{it.to==idx};if(move!=null)play(move)else selected=idx}}
  }
  Spacer(Modifier.height(10.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   s.dice.forEach{value->
    Box(Modifier.size(44.dp).graphicsLayer { rotationZ=diceRotation }.clip(RoundedCornerShape(12.dp))
     .background(Brush.verticalGradient(listOf(Color.White,Color(0xFFE8E1D2),Color(0xFF9C927F))))
     .border(1.dp,Color(0xFFFFF5DD),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){
      Text(value.toString(),color=Color(0xFF101722),fontSize=23.sp,fontWeight=FontWeight.Black)
    }
   }
   if(s.dice.isEmpty()&&s.offW<15&&s.offB<15)Button(onClick=::roll,enabled=!thinking&&(bluetoothRole==0||s.turn==bluetoothRole)&&(!ai||s.turn==1)){Text("ROLL DICE")}
  }
  Text(if(bluetoothRole!=0)"Local multiplayer • Host = light pieces • Joined phone = dark pieces" else "Bar entry • hitting blots • doubles • bearing off • offline AI",color=Color(0xFF8293B5),fontSize=9.sp,modifier=Modifier.padding(top=10.dp))
 }
}

@Composable
private fun BgPoint(index:Int,count:Int,selected:Int,legal:List<BGMove>,targets:List<BGMove>,onSelect:(Int)->Unit){
 val isSelected=selected==index;val target=if(selected== -1)legal.any{it.from== -1&&it.to==index}else targets.any{it.to==index}
 Column(Modifier.fillMaxWidth(0.16f).height(104.dp).clip(RoundedCornerShape(7.dp)).background(if(isSelected)Color(0xFF287C83)else Color(0xFF273441)).clickable{if(target)onSelect(index)else if(count!=0)onSelect(index)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  Text(index.toString(),color=Color(0xFFD8C09A),fontSize=8.sp)
  if(count!=0){val light=count>0
   repeat(kotlin.math.abs(count).coerceAtMost(5)){
    Box(Modifier.fillMaxWidth(.72f).weight(1f).padding(vertical=1.dp).clip(RoundedCornerShape(50))
     .background(Brush.verticalGradient(if(light)listOf(Color.White,Color(0xFFEBDDBF),Color(0xFF9B835E))else listOf(Color(0xFF74869B),Color(0xFF263244),Color(0xFF080D15))))
     .border(1.dp,if(light)Color(0xFFFFF1D2)else Color(0xFF90A5B8),RoundedCornerShape(50)))
   }
   Text(kotlin.math.abs(count).toString(),color=Color.White,fontSize=9.sp)}
  else if(target)Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(Color(0xFF8EEAD3)))
 }
}
