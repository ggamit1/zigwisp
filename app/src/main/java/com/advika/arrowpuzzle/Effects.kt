package com.advika.arrowpuzzle

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlin.math.*

val Pink=Color(0xFFEC407A)
val Sun=Color(0xFFFFB41D)
val Teal=Color(0xFF04AEA0)
val Violet=Color(0xFF8253E8)
val nightPalette=listOf(Color(0xFFFF76AA),Color(0xFF75BBFF),Color(0xFF4CE3CD),Color(0xFFB296FF),Sun,Color(0xFF56D9FF))
val palette=listOf(Pink,Ocean,Teal,Violet,Color(0xFFF47926),Color(0xFF00A3DC),Color(0xFF8C4EDA))

private val confettiColors=palette+Sun

private fun starPath(r:Float):Path {
    val star=Path()
    repeat(10) {
        val angle=it*PI/5-PI/2
        val length=if(it%2==0) r else r*.57f
        val x=cos(angle).toFloat()*length
        val y=sin(angle).toFloat()*length
        if(it==0) star.moveTo(x,y) else star.lineTo(x,y)
    }
    star.close()
    return star
}

@Composable
fun StarBadge(tint:Color, side:Dp, smile:Boolean=false) {
    Canvas(Modifier.size(side)) {
        val radius=size.minDimension*.43f
        val star=starPath(radius)
        translate(center.x,center.y) {
            drawPath(star,tint)
            drawPath(star,tint,style=Stroke(radius*.19f,join=StrokeJoin.Round))
            if(smile) {
                for(x in listOf(-.23f,.23f)) {
                    drawCircle(Navy,.064f*radius,Offset(x*radius,-.02f*radius))
                    drawCircle(Pink.copy(alpha=.55f),radius*.067f,Offset(x*1.48f*radius,.125f*radius))
                }
                drawArc(Navy,18f,144f,false,Offset(-radius*.135f,.04f*radius),Size(radius*.27f,radius*.23f),
                    style=Stroke(radius*.052f,cap=StrokeCap.Round))
            }
        }
    }
}

fun DrawScope.sparkles(at:Offset, distance:Float, t:Float, color:Color, kids:Boolean) {
    if(t<=0 || t>=1) return
    val count=if(kids) 13 else 7
    val fade=(1-t).coerceIn(0f,1f)
    for (i in 0 until count) {
        val a=i*2*PI/count+.35
        val dir=Offset(cos(a).toFloat(),sin(a).toFloat())
        val d=distance*(.35f+1.3f*(1-fade*fade))*(.76f+.14f*(i%3))
        val pos=at+dir*d+Offset(0f,distance*t*t*.4f)
        val c=(if(kids) palette[i%palette.size] else color).copy(alpha=fade)
        if(i%2==0) drawCircle(c,distance*.095f*fade,pos)
        else drawLine(c,pos,pos+dir*(distance*.28f*fade),distance*.085f,StrokeCap.Round)
    }
}

@Composable
fun Celebration(board:Puzzle, elapsedMs:Long, body:String, primary:String, advance:()->Unit, replay:()->Unit,
                levels:()->Unit, reduced:Boolean) {
    val pop=remember { Animatable(if(reduced) 1f else 0f) }
    val shower=remember { Animatable(if(reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if(!reduced) pop.animateTo(1f,spring(dampingRatio=.56f,stiffness=230f))
    }
    LaunchedEffect(Unit) {
        if(!reduced) shower.animateTo(1f,tween(2300,easing=LinearEasing))
    }
    Dialog(onDismissRequest=levels,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val t=shower.value
                if(t<1f) repeat(110) { i ->
                    val local=(t*1.26f-(i%12)*.018f).coerceIn(0f,1f)
                    if(local<=0f || local>=1f) return@repeat
                    val side=if(i%2==0) 1 else -1
                    val x=size.width*(.5f+side*(.04f+.58f*((i*37)%101)/100f)*sin(local*PI*.64).toFloat())
                    val y=size.height*(.47f-(1.25f+(i%9)*.15f)*local*(1-local)+1.05f*local*local)
                    val pos=Offset(x,y)
                    rotate(i*29f+local*480f,pos) {
                        val color=confettiColors[i%8].copy(alpha=min(1f,(1-local)*4))
                        drawRoundRect(color,pos,Size((5+i%4).dp.toPx(),(9+i%7).dp.toPx()),CornerRadius(2.dp.toPx()))
                    }
                }
            }
            Surface(Modifier.padding(22.dp).widthIn(max=365.dp).graphicsLayer {
                scaleX=.76f+.24f*pop.value
                scaleY=scaleX
                alpha=pop.value.coerceIn(0f,1f)
            },shape=RoundedCornerShape(32.dp),color=Paper,shadowElevation=0.dp) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.size(126.dp).background(Color(0xFFFFF4D5),CircleShape),contentAlignment=Alignment.Center) {
                        Box(Modifier.graphicsLayer { rotationZ= (pop.value-1)*65f }) {
                            StarBadge(Sun,102.dp,true)
                        }
                        Box(Modifier.align(Alignment.TopEnd)) { StarBadge(Pink,25.dp) }
                        Box(Modifier.align(Alignment.BottomStart)) { StarBadge(Teal,22.dp) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Congratulations!",color=Ink,fontWeight=FontWeight.ExtraBold,fontSize=26.sp,textAlign=TextAlign.Center)
                    Spacer(Modifier.height(7.dp))
                    Text(body,color=Slate,fontSize=16.sp,textAlign=TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.background(Soft,CircleShape).padding(horizontal=16.dp,vertical=9.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Glyph("Clock",Blue,21.dp)
                        Text("Time",color=Slate,fontSize=16.sp)
                        Text(formatTime(elapsedMs,precise=true),color=Ink,fontWeight=FontWeight.Bold,fontSize=19.sp)
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick=advance,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),
                        colors=ButtonDefaults.buttonColors(containerColor=if(board.kids) Violet else Blue,contentColor=if(board.kids) Color.White else MaterialTheme.colorScheme.onPrimary)) {
                        Text(primary,fontWeight=FontWeight.Bold,fontSize=17.sp)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                        TextButton(onClick=replay){ Text("Replay") }
                        if(board.nextId!=null) TextButton(onClick=levels){ Text("Levels") }
                    }
                }
            }
        }
    }
}
