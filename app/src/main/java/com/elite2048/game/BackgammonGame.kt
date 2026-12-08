package com.elite2048.game

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private fun bgRoll(s:BGState):BGState{
 val a=Random.nextInt(1,7);val b=Random.nextInt(1,7)
 return s.copy(dice=if(a==b)List(4){a}else listOf(maxOf(a,b),minOf(a,b)))
}
private fun bgEvaluate(s:BGState):Double{
 var whitePip=0;var blackPip=0;var madeWhite=0;var madeBlack=0;var blotsWhite=0;var blotsBlack=0
 s.points.forEachIndexed{i,v->
  if(v>0){whitePip+=v*(24-i);if(v>=2)madeWhite++;if(v==1)blotsWhite++}
  if(v<0){blackPip+=(-v)*(i+1);if(v<=-2)madeBlack++;if(v== -1)blotsBlack++}
 }
 return s.offB*125.0-s.offW*140.0+s.barW*48.0-s.barB*52.0+
  madeBlack*9.0-madeWhite*9.0+blotsWhite*6.0-blotsBlack*7.0+(whitePip-blackPip)*.55
}
// Evaluate complete turns rather than greedily scoring only the first checker move.
// bgAvailable enforces the maximum-dice and higher-die rules at every search node.
private fun bgBestTurnValue(s:BGState,depth:Int=0):Double{
 if(s.dice.isEmpty()||depth>=4||s.offW>=15||s.offB>=15)return bgEvaluate(s)
 val moves=bgAvailable(s)
 if(moves.isEmpty())return bgEvaluate(s)
 return moves.maxOf{m->
  val next=bgFinish(s,m)
  val tactical=(if(m.hit)18.0 else 0.0)+(if(m.to==24||m.to== -2)12.0 else 0.0)
  bgBestTurnValue(next,depth+1)+tactical
 }
}
private fun bgAI(s:BGState):BGMove?=bgAvailable(s).maxWithOrNull(
 compareBy<BGMove>{bgBestTurnValue(bgFinish(s,it),1)}
  .thenBy{if(it.hit)1 else 0}
  .thenBy{if(it.to==24||it.to== -2)1 else 0}
)

@Composable
internal fun BackgammonGame(){
 var s by remember{mutableStateOf(bgInitial())}
 var selected by remember{mutableIntStateOf(-9)}
 var ai by remember{mutableStateOf(true)}
 var thinking by remember{mutableStateOf(false)}
 var diceRollId by remember{mutableIntStateOf(0)}
 var rolling by remember{mutableStateOf(false)}
 var animatedMove by remember{mutableStateOf<BGMove?>(null)}
 var animatedSide by remember{mutableIntStateOf(1)}
 val moveProgress= remember{Animatable(1f)}
 val rollScope= rememberCoroutineScope()
 val diceRotation by animateFloatAsState(targetValue=diceRollId*1440f,animationSpec=tween(1050),label="dice-roll")
 val diceScale by animateFloatAsState(targetValue=if(rolling)1.12f else 1f,animationSpec=spring(dampingRatio=.34f,stiffness=420f),label="dice-bounce")
 val diceLift by animateFloatAsState(targetValue=if(rolling)-18f else 0f,animationSpec=tween(if(rolling)420 else 260),label="dice-lift")
 val diceTilt by animateFloatAsState(targetValue=if(rolling)12f else 0f,animationSpec=spring(dampingRatio=.42f,stiffness=360f),label="dice-tilt")
 var bluetoothRole by remember{mutableIntStateOf(0)}
 var matchConnected by remember{mutableStateOf(false)}
 var incomingState by remember{mutableStateOf("")}
 val legal=remember(s){bgAvailable(s)}
 val targets=legal.filter{it.from==selected}
 val bearOffTarget=targets.firstOrNull{it.to==if(s.turn==1)24 else -2}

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
  if(s.offW>=15||s.offB>=15||animatedMove!=null)return
  if(bluetoothRole!=0&&s.turn!=bluetoothRole)return
  animatedSide=s.turn
  animatedMove=m
  s=bgFinish(s,m);selected= -9
  rollScope.launch{
   moveProgress.snapTo(0f)
   moveProgress.animateTo(1f,animationSpec=tween(390))
   animatedMove=null
  }
  if(s.dice.isEmpty()||bgAvailable(s).isEmpty())finish() else publish()
 }
 fun roll(){
  if(s.offW>=15||s.offB>=15||animatedMove!=null)return
  if(bluetoothRole!=0&&s.turn!=bluetoothRole)return
  if(s.dice.isEmpty()&&!rolling){
   rolling=true
   diceRollId++
   rollScope.launch{
    // Let the dice tumble and settle before revealing the authoritative random result.
    delay(1080)
    s=bgRoll(s)
    rolling=false
    publish()
   }
  }
 }
 LaunchedEffect(s.dice,s.turn,bluetoothRole,ai){
  if(s.dice.isNotEmpty() && legal.isEmpty() && (bluetoothRole==0 || s.turn==bluetoothRole)){
   delay(350)
   if(s.dice.isNotEmpty() && bgAvailable(s).isEmpty()) finish()
  }
 }
 LaunchedEffect(s,ai,bluetoothRole,rolling){
  if(bluetoothRole==0&&ai&&s.turn==2&&s.offB<15&&!rolling){
   if(s.dice.isEmpty()){thinking=true;delay(650);roll();thinking=false}
   else if(legal.isNotEmpty()){thinking=true;delay(1250);bgAI(s)?.let{play(it)};thinking=false}
   else finish()
  }
 }
 val screenModifier=if(matchConnected) Modifier.fillMaxSize() else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
 Column(screenModifier.background(Brush.radialGradient(listOf(Color(0xFF286B4B),Color(0xFF124638),Color(0xFF071F20)))).padding(horizontal=if(matchConnected)10.dp else 12.dp,vertical=if(matchConnected)8.dp else 12.dp),
  horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=if(matchConnected)Arrangement.SpaceEvenly else Arrangement.Top){
  if(matchConnected){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
    Column{
     Text("ELITE • BACKGAMMON",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp)
     Text(if(bluetoothRole==1)"LIVE MATCH • HOST · LIGHT" else "LIVE MATCH • GUEST · DARK",color=Color(0xFF76E8D8),fontSize=9.sp,fontWeight=FontWeight.Bold)
    }
    AssistChip(onClick={s=bgInitial();selected= -9;publish()},label={Text("New game")})
   }
  }else{
   GameArtwork(3,"Backgammon")
   Text("BACKGAMMON",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp)
   Text(when{s.offW>=15->"You win!";s.offB>=15->"AI wins!";thinking->"AI is thinking…";s.dice.isEmpty()->if(s.turn==1)"Your turn — roll dice" else if(ai)"AI turn" else "Player 2 — roll dice";else->if(s.turn==1)"Your move" else if(ai)"AI is playing" else "Player 2's move"},
    color=Color(0xFF9FB6D8),modifier=Modifier.padding(6.dp))
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    FilterChip(selected=ai&&bluetoothRole==0,onClick={bluetoothRole=0;ai=true;s=bgInitial();selected= -9},label={Text("Vs AI")})
    FilterChip(selected=!ai&&bluetoothRole==0,onClick={bluetoothRole=0;ai=false;s=bgInitial();selected= -9},label={Text("2 Players")})
   }
   BluetoothGamePanel(onConnected={matchConnected=true;publish()}){role->bluetoothRole=role;ai=false;s=bgInitial();selected= -9}
  }
  Text(when{s.offW>=15->"LIGHT WINS";s.offB>=15->"DARK WINS";thinking->"AI THINKING";s.dice.isEmpty()->if(s.turn==1)"LIGHT TO MOVE" else "DARK TO MOVE";else->if(s.turn==1)"LIGHT • SELECT A CHECKER" else "DARK • SELECT A CHECKER"},
   color=if(s.turn==1)Color(0xFFFFE6B4)else Color(0xFFB7C9E6),fontSize=if(matchConnected)12.sp else 11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
   Text("LIGHT  ${s.offW}/15",color=Color(0xFFF3D6A0),fontSize=12.sp,fontWeight=FontWeight.Bold)
   Text("BAR  ${s.barW} : ${s.barB}",color=Color.White,fontSize=12.sp,modifier=Modifier.clickable(enabled=!thinking&&((s.turn==1&&s.barW>0)||(s.turn==2&&s.barB>0))&&(bluetoothRole==0||s.turn==bluetoothRole)){selected= -1}.padding(6.dp))
   Text("DARK  ${s.offB}/15",color=Color(0xFFB7C9E6),fontSize=12.sp,fontWeight=FontWeight.Bold)
  }
  if(bearOffTarget!=null&&s.dice.isNotEmpty()){
   Button(onClick={play(bearOffTarget)},enabled=!thinking&&(bluetoothRole==0||s.turn==bluetoothRole),
    colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFB77B45),contentColor=Color.White),
    modifier=Modifier.fillMaxWidth(.72f).height(42.dp)){
    Text(if(s.turn==1)"LIGHT • BEAR OFF" else "DARK • BEAR OFF",fontWeight=FontWeight.Black,letterSpacing=1.sp)
   }
  }
  BGBoard(
   state=s,selected=selected,legal=legal,reverse=matchConnected&&bluetoothRole==2,
   animatedMove=animatedMove,animatedSide=animatedSide,moveProgress=moveProgress.value,
   onPointTap={idx->
    val move=targets.firstOrNull{it.to==idx}
    if(move!=null)play(move)
    else if((s.turn==1&&s.barW>0)||(s.turn==2&&s.barB>0))selected= -1
    else if((s.turn==1&&s.points[idx]>0)||(s.turn==2&&s.points[idx]<0))selected=idx
    else selected=-9
   },
   onBarTap={if((s.turn==1&&s.barW>0)||(s.turn==2&&s.barB>0))selected=-1}
  )
  if(s.dice.isNotEmpty()) Text("DICE  ${s.dice.joinToString("  •  ")}",color=Color(0xFFFFE7B8),fontSize=12.sp,fontWeight=FontWeight.Black,letterSpacing=1.5.sp)
  Row(Modifier.fillMaxWidth().padding(vertical=if(matchConnected)2.dp else 8.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
   if(s.dice.isEmpty()&&s.offW<15&&s.offB<15){
    BGDie(0,Modifier.size(if(matchConnected)60.dp else 56.dp).graphicsLayer{rotationX=diceRotation+diceTilt;rotationY=diceRotation*.72f-diceTilt;rotationZ=diceRotation*.38f;cameraDistance=12f*density;scaleX=diceScale;scaleY=diceScale;translationY=diceLift*density})
    Spacer(Modifier.width(13.dp))
    BGDie(0,Modifier.size(if(matchConnected)60.dp else 56.dp).graphicsLayer{rotationX=-diceRotation-diceTilt;rotationY=diceRotation*.84f+diceTilt;rotationZ=-diceRotation*.34f;cameraDistance=12f*density;scaleX=diceScale;scaleY=diceScale;translationY=diceLift*density*.72f})
    Spacer(Modifier.width(14.dp))
    Button(onClick=::roll,enabled=!thinking&&!rolling&&(bluetoothRole==0||s.turn==bluetoothRole)&&(!ai||s.turn==1),
     colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF7044B8),contentColor=Color.White)){
     Text(if(rolling)"ROLLING…" else "ROLL DICE",fontWeight=FontWeight.Black,letterSpacing=1.sp)
    }
   }else{
    s.dice.forEachIndexed{idx,value->
     BGDie(value,Modifier.padding(horizontal=4.dp).size(if(matchConnected)60.dp else 56.dp).graphicsLayer{
      rotationX=if(idx%2==0)diceRotation else -diceRotation
      rotationY=diceRotation*.7f;rotationZ=diceRotation*.3f;cameraDistance=12f*density;scaleX=diceScale;scaleY=diceScale
     })
    }
   }
  }
  if(matchConnected) Text("Tap a checker, then a glowing point. Tap BAR to enter a hit checker.",color=Color(0xFF9EABC2),fontSize=10.sp)
  else Text("Bar entry • hits • doubles • legal bearing-off • offline AI",color=Color(0xFF8293B5),fontSize=9.sp,modifier=Modifier.padding(top=10.dp))
 }
}

@Composable
private fun BGDie(value:Int,modifier:Modifier=Modifier){
 Box(modifier
  .shadow(18.dp,RoundedCornerShape(15.dp),clip=false)
  .clip(RoundedCornerShape(15.dp))
  .background(Brush.linearGradient(
   colors=listOf(Color(0xFFFFFFFF),Color(0xFFFFF9EA),Color(0xFFE9D9B8),Color(0xFFB99A6D),Color(0xFFF9EBCF)),
   start=Offset.Zero,end=Offset(180f,220f)))
  .border(1.6.dp,Color(0xFFFFE6B5),RoundedCornerShape(15.dp))){
  Canvas(Modifier.fillMaxSize()){
   val w=size.width;val h=size.height
   drawRoundRect(Brush.linearGradient(listOf(Color(0x66FFFFFF),Color.Transparent,Color(0x55916B3F))),
    topLeft=Offset(2f,2f),size=Size(w-4f,h-4f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(w*.13f))
   drawLine(Color(0x99FFFFFF),Offset(w*.14f,h*.08f),Offset(w*.86f,h*.08f),strokeWidth=2f)
   val r=size.minDimension*.075f
   val left=w*.25f;val cx=w*.5f;val right=w*.75f
   val top=h*.25f;val cy=h*.5f;val bottom=h*.75f
   val dots=when(value){
    1->listOf(Offset(cx,cy))
    2->listOf(Offset(left,top),Offset(right,bottom))
    3->listOf(Offset(left,top),Offset(cx,cy),Offset(right,bottom))
    4->listOf(Offset(left,top),Offset(right,top),Offset(left,bottom),Offset(right,bottom))
    5->listOf(Offset(left,top),Offset(right,top),Offset(cx,cy),Offset(left,bottom),Offset(right,bottom))
    6->listOf(Offset(left,top),Offset(right,top),Offset(left,cy),Offset(right,cy),Offset(left,bottom),Offset(right,bottom))
    else->emptyList()
   }
   dots.forEach{p->
    drawCircle(Color(0x553C2416),r*1.22f,Offset(p.x+1.5f,p.y+2f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3B3027),Color(0xFF090B10)),center=Offset(p.x-r*.25f,p.y-r*.3f),radius=r*1.7f),r,p)
    drawCircle(Color(0x663B2414),r, p,style=Stroke(1f))
   }
  }
 }
}

@Composable
private fun BGBoard(
 state:BGState,selected:Int,legal:List<BGMove>,reverse:Boolean=false,
 animatedMove:BGMove?=null,animatedSide:Int=1,moveProgress:Float=1f,
 onPointTap:(Int)->Unit,onBarTap:()->Unit
){
 val glowTransition= rememberInfiniteTransition(label="board-target-glow")
 val targetGlow by glowTransition.animateFloat(initialValue=.28f,targetValue=.82f,
  animationSpec=infiniteRepeatable(animation=tween(780),repeatMode=RepeatMode.Reverse),label="target-glow")
 val selectedPulse by glowTransition.animateFloat(initialValue=.96f,targetValue=1.055f,
  animationSpec=infiniteRepeatable(animation=tween(620),repeatMode=RepeatMode.Reverse),label="selected-pulse")
 BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=2.dp)){
  val boardHeight=(maxWidth*1.52f).coerceIn(480.dp,680.dp)
  Canvas(Modifier.fillMaxWidth().height(boardHeight).clip(RoundedCornerShape(23.dp))
   .pointerInput(state,selected,legal){detectTapGestures{tap->
    val w=size.width;val h=size.height;val x=tap.x/w;val y=tap.y/h
    if(x in .455f.. .545f){onBarTap()}
    else{
     val left=x<.455f
     val usableX=if(left)x/.455f else (x-.545f)/.455f
     val col=(usableX*6f).toInt().coerceIn(0,5)
     val displayIdx=if(y<.5f){if(left)12+col else 18+col}else{if(left)11-col else 5-col}
     val idx=if(reverse)23-displayIdx else displayIdx
     onPointTap(idx)
    }
   }}){
   val w=size.width;val h=size.height;val barL=w*.455f;val barR=w*.545f
   drawRoundRect(brush=Brush.linearGradient(listOf(Color(0xFFE7B873),Color(0xFF89552D),Color(0xFF3B2117),Color(0xFF9A6034),Color(0xFFE0AE68))),cornerRadius=androidx.compose.ui.geometry.CornerRadius(28f))
   // Fine timber grain and inset gold frame.
   for(i in 0..34){
    val yy=12f+(h-24f)*i/34f
    drawLine(Color(if(i%2==0)0x267A421F else 0x18FFE0A0),Offset(12f,yy),Offset(w-12f,yy),strokeWidth=if(i%5==0)2f else 1f)
   }
   // Layered lacquered-wood frame with inner gold pinstripe and bevel.
   drawRoundRect(color=Color(0xAA1A0D08),topLeft=Offset(2f,3f),size=Size(w-4f,h-4f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(28f),style=Stroke(7f))
   drawRoundRect(color=Color(0xFFFFD18B),topLeft=Offset(5f,5f),size=Size(w-10f,h-10f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(25f),style=Stroke(3f))
   drawRoundRect(brush=Brush.linearGradient(listOf(Color(0xFF8A5837),Color(0xFF24140F),Color(0xFF70452D),Color(0xFF2C211B),Color(0xFF9A6338))),topLeft=Offset(10f,10f),size=Size(w-20f,h-20f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(20f))
   drawRoundRect(brush=Brush.linearGradient(listOf(Color(0xFFFFE3A7),Color(0xFF8E5B30),Color(0xFFFFD58B))),topLeft=Offset(15f,15f),size=Size(w-30f,h-30f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(16f),style=Stroke(2.2f))
   drawRoundRect(color=Color(0x99F3C77F),topLeft=Offset(20f,20f),size=Size(w-40f,h-40f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f),style=Stroke(1f))
   for(i in 0..22){val yy=18f+(h-36f)*i/22f;drawLine(Color(0x187FE5A0),Offset(18f,yy),Offset(w-18f,yy),strokeWidth=1f)}
   drawRoundRect(brush=Brush.verticalGradient(listOf(Color(0xFF9A6338),Color(0xFF5B351F),Color(0xFF9A6338))),topLeft=Offset(barL,7f),size=Size(barR-barL,h-14f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(9f))
   drawLine(Color(0xFFFFE3A7),Offset(barL+5,h*.5f),Offset(barR-5,h*.5f),strokeWidth=2.4f)
   drawLine(Color(0x88401F10),Offset(barL+2f,18f),Offset(barL+2f,h-18f),strokeWidth=2f)
   drawLine(Color(0x88FFE0A0),Offset(barR-2f,18f),Offset(barR-2f,h-18f),strokeWidth=1.4f)
   // Subtle center medallion and engraved hinge detail.
   drawCircle(brush=Brush.radialGradient(listOf(Color(0xFFB98A4B),Color(0xFF4A2918)),center=Offset(w*.5f,h*.5f),radius=w*.055f),radius=w*.035f,center=Offset(w*.5f,h*.5f))
   drawCircle(Color(0xFFFFD98F),radius=w*.025f,center=Offset(w*.5f,h*.5f),style=Stroke(1.4f))
   val leftW=barL-9f;val rightW=w-barR-9f
   fun centerX(col:Int):Float=if(col<6)5f+leftW/6f*(col+.5f) else barR+4f+rightW/6f*(col-6+.5f)
   fun drawPoint(idx:Int,col:Int,top:Boolean){
    val cx=centerX(col);val cw=if(col<6)leftW/6f else rightW/6f
    val isSelected=selected==idx
    val isTarget=legal.any{it.to==idx}
    if(isSelected||isTarget){
     val glowAlpha=if(isSelected).28f+targetGlow*.42f else targetGlow*.42f
     drawRoundRect(color=if(isSelected)Color(0xFF9A75FF).copy(alpha=glowAlpha)else Color(0xFF5CEBD8).copy(alpha=glowAlpha),
      topLeft=Offset(cx-cw*.48f,if(top)7f else h*.5f+2f),size=Size(cw*.96f,h*.49f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(8f))
     if(isTarget)drawRoundRect(color=Color(0x995CEBD8).copy(alpha=targetGlow),
      topLeft=Offset(cx-cw*.42f,if(top)10f else h*.5f+5f),size=Size(cw*.84f,h*.46f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(7f),style=Stroke(2.2f))
    }
    val path=Path()
    if(top){path.moveTo(cx-cw*.43f,9f);path.lineTo(cx+cw*.43f,9f);path.lineTo(cx,h*.425f);path.close()}
    else{path.moveTo(cx-cw*.43f,h-9f);path.lineTo(cx+cw*.43f,h-9f);path.lineTo(cx,h*.575f);path.close()}
    val warm=idx%2==0
    drawPath(path,if(warm)Brush.verticalGradient(listOf(Color(0xFFFFD27A),Color(0xFFB56A32)))else Brush.verticalGradient(listOf(Color(0xFFF3E4C5),Color(0xFF9E815B))))
    val count=state.points[idx]-(if(animatedMove?.to==idx)if(animatedSide==1)1 else -1 else 0)
    if(count!=0){
     val light=count>0;val pieces=kotlin.math.abs(count).coerceAtMost(5)
     val baseR=(cw*.37f).coerceAtMost(h*.034f)
     val r=baseR*(if(isSelected)selectedPulse else 1f)
     repeat(pieces){n->
      val cy=if(top)15f+r+n*(r*2f+3f) else h-15f-r-n*(r*2f+3f)
      val fill=if(light)Brush.radialGradient(listOf(Color(0xFFFFF9E8),Color(0xFFE6D4B0),Color(0xFF90734D)),center=Offset(cx-r*.25f,cy-r*.3f),radius=r*1.8f)
       else Brush.radialGradient(listOf(Color(0xFFFF716B),Color(0xFFE51F2A),Color(0xFF710D1B)),center=Offset(cx-r*.2f,cy-r*.3f),radius=r*1.8f)
      // Deep contact shadow, polished enamel body, double metal rim and specular highlight.
      drawCircle(color=Color(0xAA120B08),radius=r*1.16f,center=Offset(cx+r*.12f,cy+r*.22f))
      drawCircle(brush=Brush.radialGradient(
       listOf(if(light)Color(0xFFFFFFFF)else Color(0xFFFFAAA0),if(light)Color(0xFFF0DFC0)else Color(0xFFE92A35),if(light)Color(0xFFB18A58)else Color(0xFF790B18)),
       center=Offset(cx-r*.30f,cy-r*.38f),radius=r*1.9f),radius=r*1.04f,center=Offset(cx,cy))
      drawCircle(color=if(light)Color(0xFFFFE9C0)else Color(0xFFFF817B),radius=r*.96f,center=Offset(cx,cy),style=Stroke(2.2f))
      drawCircle(color=if(light)Color(0xFF9B774B)else Color(0xFF8F101B),radius=r*.82f,center=Offset(cx,cy),style=Stroke(1.2f))
      drawCircle(color=if(light)Color(0x77FFFFFF)else Color(0x66FFD0C8),radius=r*.68f,center=Offset(cx-r*.04f,cy-r*.04f),style=Stroke(1.2f))
      drawOval(brush=Brush.radialGradient(listOf(Color(0x88FFFFFF),Color.Transparent),center=Offset(cx-r*.32f,cy-r*.48f),radius=r*.78f),
       topLeft=Offset(cx-r*.64f,cy-r*.78f),size=Size(r*.92f,r*.42f))
     }
     if(kotlin.math.abs(count)>5)drawCircle(Color(0xFFE7D8BC),r*.48f,Offset(cx,if(top)h*.40f else h*.60f))
    }
   }
   for(col in 0..11){
    val topDisplay=if(col<6)12+col else 18+(col-6)
    val bottomDisplay=if(col<6)11-col else 5-(col-6)
    val topIdx=if(reverse)23-topDisplay else topDisplay
    val bottomIdx=if(reverse)23-bottomDisplay else bottomDisplay
    drawPoint(topIdx,col,true);drawPoint(bottomIdx,col,false)
   }
   // Animate the moved checker over the board while temporarily hiding its settled copy.
   animatedMove?.let{move->
    fun pointLocation(index:Int):Offset{
     if(index<0)return Offset((barL+barR)*.5f,if(animatedSide==1)h*.77f else h*.23f)
     if(index>=24)return Offset(w*.94f,if(animatedSide==1)h*.94f else h*.06f)
     var foundCol=0;var isTop=false
     for(col in 0..11){
      val ti=if(col<6)12+col else 18+(col-6)
      val bi=if(col<6)11-col else 5-(col-6)
      if((if(reverse)23-ti else ti)==index){foundCol=col;isTop=true;break}
      if((if(reverse)23-bi else bi)==index){foundCol=col;isTop=false;break}
     }
     val x=centerX(foundCol)
     val y=if(isTop)h*.16f else h*.84f
     return Offset(x,y)
    }
    val start=pointLocation(move.from)
    val end=pointLocation(move.to)
    val t=moveProgress.coerceIn(0f,1f)
    val eased=t*t*(3f-2f*t)
    val isBearingOff=move.to==24||move.to== -2
    val control=Offset((start.x+end.x)*.5f,
     if(animatedSide==1)minOf(start.y,end.y)-h*.19f else maxOf(start.y,end.y)+h*.19f)
    val p=if(isBearingOff){
     val inv=1f-eased
     Offset(inv*inv*start.x+2f*inv*eased*control.x+eased*eased*end.x,
      inv*inv*start.y+2f*inv*eased*control.y+eased*eased*end.y)
    }else Offset(start.x+(end.x-start.x)*eased,start.y+(end.y-start.y)*eased)
    if(isBearingOff){
     val trail=Path().apply{
      moveTo(start.x,start.y)
      quadraticTo(control.x,control.y,p.x,p.y)
     }
     drawPath(trail,Color(0xFFFFD98A).copy(alpha=(1f-eased)*.78f),
      style=Stroke(width=4f*(1f-eased)+1f))
     val halo=(1f-eased)*.72f
     drawCircle(Color(0xFFFFD98A).copy(alpha=halo),w*.055f*(1f-eased*.45f),p)
     drawCircle(Color.White.copy(alpha=halo),w*.025f*(1f-eased*.45f),p,style=Stroke(2f))
    }
    val radius=minOf(w*.035f,12f)
    val light=animatedSide==1
    drawCircle(Color(0xAA050505),radius*1.22f,Offset(p.x+2f,p.y+3f))
    drawCircle(brush=Brush.radialGradient(
     listOf(if(light)Color.White else Color(0xFFFFAAA0),if(light)Color(0xFFE6D4B0)else Color(0xFFE51F2A),if(light)Color(0xFF90734D)else Color(0xFF710D1B)),
     center=Offset(p.x-radius*.28f,p.y-radius*.32f),radius=radius*1.9f),radius=radius*1.08f,center=p)
    drawCircle(if(light)Color(0xFFFFE9C0)else Color(0xFFFF817B),radius*.96f,p,style=Stroke(2.2f))
    drawCircle(Color(0x88FFFFFF),radius*.55f,Offset(p.x-radius*.2f,p.y-radius*.28f),style=Stroke(1.2f))
    if(move.hit){
     val capturedWhite=animatedSide==2
     val capturedTop=capturedWhite==!reverse
     val barEnd=Offset((barL+barR)*.5f,if(capturedTop)h*.5f-18f else h*.5f+18f)
     val hitT=t*t*(3f-2f*t)
     val captured=Offset(end.x+(barEnd.x-end.x)*hitT,end.y+(barEnd.y-end.y)*hitT)
     val impact=(1f-t).coerceIn(0f,1f)
     val capturedColor=if(capturedWhite)Color(0xFFE9D9B9)else Color(0xFFE51F2A)
     val capturedRim=if(capturedWhite)Color(0xFFFFF0D0)else Color(0xFFFF9B91)
     drawCircle(Color(0xFFFFD36E).copy(alpha=impact*.75f),radius*(1.3f+impact*.65f),end,style=Stroke(3f+impact*2f))
     drawCircle(Color(0xAA050505),radius*1.22f,Offset(captured.x+2f,captured.y+3f))
     drawCircle(capturedColor,radius*1.08f,captured)
     drawCircle(capturedRim,radius*.96f,captured,style=Stroke(2.2f))
     drawCircle(Color(0x88FFFFFF),radius*.55f,Offset(captured.x-radius*.2f,captured.y-radius*.28f),style=Stroke(1.2f))
    }
   }
   if(state.barW+state.barB>0){
    val white=(state.barW-(if(animatedMove?.hit==true&&animatedSide==2)1 else 0)).coerceAtLeast(0).coerceAtMost(5)
    val black=(state.barB-(if(animatedMove?.hit==true&&animatedSide==1)1 else 0)).coerceAtLeast(0).coerceAtMost(5)
    val total=(white+black).coerceAtMost(10)
    repeat(total){n->
     val isWhite=n<white
     val localIndex=if(isWhite)n else n-white
     val whiteOnTop=!reverse
     val topSide=if(isWhite)whiteOnTop else !whiteOnTop
     val cy=if(topSide)h*.5f-8f-localIndex*minOf(w*.055f,18f) else h*.5f+8f+localIndex*minOf(w*.055f,18f)
     val cx=(barL+barR)*.5f;val radius=minOf(w*.035f,12f)
     drawCircle(if(isWhite)Color(0xFFE9D9B9)else Color(0xFFE51F2A),radius=radius,center=Offset(cx,cy))
     drawCircle(if(isWhite)Color(0xFFFFF0D0)else Color(0xFFFF9B91),radius=radius,center=Offset(cx,cy),style=Stroke(1.5f))
    }
   }
  }
 }
 Row(Modifier.fillMaxWidth().padding(top=7.dp),horizontalArrangement=Arrangement.SpaceBetween){
  Text("LIGHT • BAR ${state.barW}",color=Color(0xFFFFE6B8),fontSize=10.sp,fontWeight=FontWeight.Bold)
  Text("DARK • BAR ${state.barB}",color=Color(0xFFFFC5C5),fontSize=10.sp,fontWeight=FontWeight.Bold)
 }
}
