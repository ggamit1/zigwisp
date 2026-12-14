package com.advika.arrowpuzzle

import android.os.SystemClock
import kotlinx.coroutines.delay
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable
fun Glyph(icon: String, tint: Color=Blue, size: Dp=26.dp) {
    Canvas(Modifier.size(size)) {
        val unit=this.size.width/24f
        scale(unit,unit,Offset.Zero) {
            fun line(x:Float,y:Float,u:Float,v:Float,w:Float=2f) =
                drawLine(tint, Offset(x,y),Offset(u,v),w,StrokeCap.Round)
            val outline=Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            val p=Path()
            when(icon) {
                "Back" -> { line(15f,4f,7f,12f,2.6f);line(7f,12f,15f,20f,2.6f) }
                "Next" -> { line(9f,4f,17f,12f);line(17f,12f,9f,20f) }
                "Hint" -> {
                    p.moveTo(8.6f,16f)
                    p.cubicTo(8.6f,13f,5f,12.5f,5f,8f)
                    p.cubicTo(5f,-.6f,19f,-.6f,19f,8f)
                    p.cubicTo(19f,12.5f,15.4f,13f,15.4f,16f)
                    p.close()
                    drawPath(p,tint,style=outline)
                    line(9.5f,19f,14.5f,19f);line(11f,22f,13f,22f)
                }
                "Sun" -> {
                    drawCircle(tint,4.5f,Offset(12f,12f),style=outline)
                    repeat(8) { i ->
                        val angle=i*PI/4
                        val x=cos(angle).toFloat()
                        val y=sin(angle).toFloat()
                        line(12+8*x,12+8*y,12+11*x,12+11*y)
                    }
                }
                "Moon" -> {
                    p.moveTo(20.8f,14.5f)
                    p.cubicTo(17f,25f,1f,21.5f,3.1f,10f)
                    p.cubicTo(3.7f,6.4f,6.6f,3.7f,10f,3f)
                    p.cubicTo(6f,11f,13f,18f,20.8f,14.5f)
                    drawPath(p,tint,style=outline)
                }
                "Clock" -> {
                    drawCircle(tint,9.5f,Offset(12f,12f),style=outline)
                    line(12f,6.5f,12f,12f)
                    line(12f,12f,16f,14.5f)
                }
                "Settings" -> {
                    for (i in 0..7) for (j in 0..3) {
                        val angle=(i*45+listOf(-16,-10,10,16)[j])*PI/180
                        val r=if (j in 1..2) 11f else 8.8f
                        val x=12+r*cos(angle).toFloat()
                        val y=12+r*sin(angle).toFloat()
                        if(i+j==0) p.moveTo(x,y) else p.lineTo(x,y)
                    }
                    p.close();drawPath(p,tint,style=outline)
                    drawCircle(tint,3.6f,Offset(12f,12f),style=outline)
                }
                "Grid" -> for (v in listOf(8f,16f)) {
                    line(v,2f,v,22f); line(2f,v,22f,v)
                }
                "Remaining" -> {
                    line(5f,19f,19f,5f,3f);line(8f,5f,19f,5f,3f);line(19f,5f,19f,16f,3f)
                }
                "Heart" -> {
                    p.moveTo(12f,22f)
                    p.cubicTo(-10f,8f,5f,-4.5f,12f,5.7f)
                    p.cubicTo(19f,-4.5f,34f,8f,12f,22f)
                    drawPath(p,tint)
                }
                "Check" -> {line(4f,12f,10f,18f,2.6f);line(10f,18f,21f,6f,2.6f)}
                "Lock" -> {
                    drawRoundRect(tint,Offset(4f,10f),androidx.compose.ui.geometry.Size(16f,12f),
                        androidx.compose.ui.geometry.CornerRadius(3f))
                    drawArc(tint,180f,180f,false,Offset(7f,3f),
                        androidx.compose.ui.geometry.Size(10f,16f),style=outline)
                }
            }
        }
    }
}

@Composable
private fun PuzzleTimer(time: PlayTime) {
    var elapsed by remember(time) { mutableLongStateOf(time.elapsed(SystemClock.elapsedRealtime())) }
    LaunchedEffect(time) {
        while(time.startedAt!=null) {
            delay(1000L-elapsed%1000)
            elapsed=time.elapsed(SystemClock.elapsedRealtime())
        }
    }
    val label=formatTime(elapsed)
    Row(Modifier.background(Soft,CircleShape).padding(horizontal=11.dp,vertical=7.dp)
        .clearAndSetSemantics { contentDescription="Elapsed time $label" },
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Glyph("Clock",Blue,18.dp)
        Text(label,color=Ink,fontSize=16.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
fun Header(board: Puzzle, turn: Attempt, compact: Boolean, reduced:Boolean, back: ()->Unit, settings: ()->Unit) {
    val title=board.title
    val bounce=remember(board) {Animatable(1f)}
    LaunchedEffect(board,turn.active.size) {
        if(!reduced && turn.active.size < board.ids.size) {
            bounce.snapTo(1.32f)
            bounce.animateTo(1f,spring(dampingRatio=.4f,stiffness=260f))
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.SpaceBetween) {
        IconButton(onClick=back,modifier=Modifier.semantics { contentDescription="Back to levels" }) { Glyph("Back") }
        Text(title,Modifier.weight(1f),color=Ink,fontWeight=FontWeight.Bold,fontSize=22.sp)
        PuzzleTimer(turn.time)
        Spacer(Modifier.width(4.dp))
        IconButton(onClick=settings,modifier=Modifier.semantics { contentDescription="Settings" }) { Glyph("Settings") }
    }
    if(!compact) Spacer(Modifier.height(9.dp))
    Box(Modifier.fillMaxWidth().padding(horizontal=21.dp),contentAlignment=Alignment.Center) {
        Row(Modifier.align(Alignment.CenterStart).background(Soft,RoundedCornerShape(12.dp))
            .padding(horizontal=13.dp,vertical=8.dp).clearAndSetSemantics { contentDescription=if(turn.active.size==1) "1 arrow left" else "${turn.active.size} arrows left" },
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            Glyph("Remaining",Slate,17.dp)
            Text(turn.active.size.toString(),Modifier.graphicsLayer { scaleX=bounce.value; scaleY=scaleX },color=Slate,fontSize=15.sp,fontWeight=FontWeight.Bold)
        }
        if (board.kids) {
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                listOf(Pink,Sun,Teal).forEachIndexed { i,color ->
                    Box(Modifier.graphicsLayer {
                        if(i==turn.active.size%3) {
                            scaleX=bounce.value;scaleY=scaleX;rotationZ=(bounce.value-1)*70
                        }
                    }) { StarBadge(color,28.dp) }
                }
            }
        } else Row(Modifier.semantics { contentDescription=if(turn.hearts==1) "1 heart left" else "${turn.hearts} hearts left" },
            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            repeat(3) { Glyph("Heart",if (it<turn.hearts) Red else Outline,29.dp) }
        }
        Text(board.difficulty,Modifier.align(Alignment.CenterEnd).background(Soft,RoundedCornerShape(12.dp))
            .padding(horizontal=13.dp,vertical=9.dp),fontWeight=FontWeight.SemiBold,fontSize=14.sp,color=Slate)
    }
}

@Composable
fun Action(icon:String, compact:Boolean, enabled:Boolean=true, badge:Int?=null, active:Boolean=true, action:()->Unit) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        val d=if(compact) 48.dp else 58.dp
        Box {
            Box(Modifier.size(d).shadow(5.dp,CircleShape,ambientColor=Slate,spotColor=Color(0xFF7E9AC6))
                .background(CardColor,CircleShape).border(1.dp,Outline,CircleShape).clip(CircleShape)
                .clickable(enabled=enabled,role=Role.Button,onClick=action).semantics {
                    contentDescription=icon
                    stateDescription=if(badge!=null && badge<0) "Unlimited" else if(badge!=null) "$badge remaining" else if(active) "On" else "Off"
                },contentAlignment=Alignment.Center) {
                Glyph(icon,if (enabled && active) Blue else Color(0xFF9EACC4),if(compact) 23.dp else 28.dp)
            }
            if (badge!=null) Box(Modifier.align(Alignment.TopEnd).offset(3.dp,(-4).dp)
                .size(25.dp).background(if(badge<0) Pink else if(badge>0) Ocean else Color(0xFF51617B),CircleShape).border(1.dp,Paper,CircleShape),
                contentAlignment=Alignment.Center) {
                Text(if(badge<0) "∞" else "$badge",fontSize=if(badge<0) 19.sp else 12.sp,fontWeight=FontWeight.Bold,color=Color.White)
            }
        }
        if (!compact) Text(icon,Modifier.padding(top=9.dp),color=Slate,fontWeight=FontWeight.Medium,fontSize=14.sp)
    }
}
