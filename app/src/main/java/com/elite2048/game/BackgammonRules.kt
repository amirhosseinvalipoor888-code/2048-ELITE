package com.elite2048.game

internal data class BGState(val points:List<Int>,val barW:Int=0,val barB:Int=0,val offW:Int=0,val offB:Int=0,val turn:Int=1,val dice:List<Int> = emptyList())
internal data class BGMove(val from:Int,val to:Int,val die:Int,val hit:Boolean=false)

internal fun bgInitial()=BGState(List(24){i->when(i){0->2;11->5;16->3;18->5;23->-2;12->-5;7->-3;5->-5;else->0}})
internal fun bgIsHome(s:BGState,side:Int):Boolean=when(side){1->s.barW==0&&(0..17).none{s.points[it]>0};2->s.barB==0&&(6..23).none{s.points[it]<0};else->false}

internal fun bgMovesFor(s:BGState,side:Int,die:Int):List<BGMove>{
 if(s.points.size!=24||side !in 1..2||die !in 1..6)return emptyList()
 val out=mutableListOf<BGMove>()
 val bar=if(side==1)s.barW else s.barB
 if(bar>0){
  val to=if(side==1)die-1 else 24-die
  if(to in 0..23){val v=s.points[to];val blocked=if(side==1)v< -1 else v>1
   if(!blocked)out+=BGMove(-1,to,die,if(side==1)v== -1 else v==1)}
  return out
 }
 for(from in 0..23){
  if(if(side==1)s.points[from]<=0 else s.points[from]>=0)continue
  val to=if(side==1)from+die else from-die
  if(to in 0..23){val v=s.points[to];val blocked=if(side==1)v< -1 else v>1
   if(!blocked)out+=BGMove(from,to,die,if(side==1)v== -1 else v==1)
   continue
  }
  if(!bgIsHome(s,side))continue
  val exact=if(side==1)to==24 else to== -1
  val fartherChecker=if(side==1)(from+1..23).any{s.points[it]>0}else(0 until from).any{s.points[it]<0}
  val overshoot=if(side==1)to>24 else to< -1
  if(exact||(overshoot&&!fartherChecker))out+=BGMove(from,if(side==1)24 else -2,die)
 }
 return out
}

internal fun bgMove(s:BGState,m:BGMove):BGState{
 require(s.turn in 1..2&&m.die in 1..6)
 require(m in bgMovesFor(s,s.turn,m.die)){"Illegal backgammon move: $m"}
 val p=s.points.toMutableList();var bw=s.barW;var bb=s.barB;var ow=s.offW;var ob=s.offB
 val sign=if(s.turn==1)1 else -1
 if(m.from== -1){if(s.turn==1)bw-- else bb--}else p[m.from]-=sign
 when{
  m.to==24->ow++
  m.to== -2->ob++
  m.hit->{if(s.turn==1){p[m.to]=1;bb++}else{p[m.to]= -1;bw++}}
  else->p[m.to]+=sign
 }
 return s.copy(points=p,barW=bw,barB=bb,offW=ow,offB=ob)
}

internal fun bgAvailable(s:BGState):List<BGMove>{
 if(s.dice.isEmpty()||s.turn !in 1..2||s.dice.any{it !in 1..6})return emptyList()
 fun sequences(st:BGState,remaining:List<Int>,path:List<BGMove>):List<List<BGMove>>{
  if(remaining.isEmpty())return listOf(path)
  val choices=remaining.indices.flatMap{i->bgMovesFor(st,st.turn,remaining[i]).map{i to it}}
  if(choices.isEmpty())return listOf(path)
  return choices.flatMap{(i,m)->sequences(bgMove(st,m),remaining.toMutableList().also{it.removeAt(i)},path+m)}
 }
 val all=sequences(s,s.dice,emptyList());val maxUsed=all.maxOfOrNull{it.size}?:0
 if(maxUsed==0)return emptyList()
 val best=all.filter{it.size==maxUsed}
 if(maxUsed==1&&s.dice.size==2&&s.dice[0]!=s.dice[1]){
  val high=s.dice.maxOrNull()!!
  val highMoves=best.flatMap{it}.filter{it.die==high}
  if(highMoves.isNotEmpty())return highMoves.distinctBy{Triple(it.from,it.to,it.die)}
 }
 return best.mapNotNull{it.firstOrNull()}.distinctBy{Triple(it.from,it.to,it.die)}
}
internal fun bgFinish(s:BGState,m:BGMove):BGState{
 require(m in bgAvailable(s)){"Move must be legal in the current dice sequence"}
 val next=bgMove(s,m);val dice=s.dice.toMutableList().also{it.remove(m.die)}
 return next.copy(dice=dice)
}
