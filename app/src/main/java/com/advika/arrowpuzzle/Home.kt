package com.advika.arrowpuzzle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

private val Mode.tint get() = when(this) {
    Mode.BEGINNER -> Color(0xFF008C79)
    Mode.MEDIUM -> Blue
    Mode.CHALLENGE -> Color(0xFFF1712A)
    Mode.SHAPES -> Pink
    Mode.KIDS -> Violet
}

private val routes = listOf(
    Arrow("a",listOf(Cell(0,3),Cell(0,0),Cell(4,0))),
    Arrow("b",listOf(Cell(6,0),Cell(6,4),Cell(4,4),Cell(4,2),Cell(2,2))),
    Arrow("c",listOf(Cell(0,5),Cell(2,5),Cell(2,4))),
    Arrow("d",listOf(Cell(6,6),Cell(1,6)))
)

@Composable
private fun RouteArt(modifier: Modifier) {
    Canvas(modifier) {
        val pitch=size.minDimension/8.4f
        val origin=center-Offset(3f,3f)*pitch
        for (x in 0..6) for (y in 0..6)
            drawCircle(Color.White.copy(alpha=.32f),pitch*.08f,origin+Offset(x*pitch,y*pitch))
        val colors=listOf(Color.White,Color(0xFF66FFE1),Color(0xFFFFD574),Color.White)
        val line=Path()
        val head=Path()
        routes.forEachIndexed { i,a -> drawArrow(a,origin,pitch,colors[i],0f,pitch*.32f,line,head) }
    }
}

@Composable
private fun ModeBadge(mode: Mode) {
    Box(Modifier.size(46.dp).background(mode.tint.copy(alpha=.1f),RoundedCornerShape(15.dp)),
        contentAlignment=Alignment.Center) {
        when(mode) {
            Mode.KIDS -> StarBadge(Violet,29.dp,true)
            Mode.SHAPES -> Glyph("Heart",Pink,26.dp)
            else -> Canvas(Modifier.size(30.dp)) {
                val unit=size.width/10
                val arrows=when(mode) {
                    Mode.BEGINNER -> listOf(Arrow("a",listOf(Cell(2,8),Cell(2,3),Cell(8,3))))
                    Mode.MEDIUM -> listOf(routes[0],routes[3])
                    else -> listOf(routes[0],routes[1],routes[3])
                }
                val origin=if(mode==Mode.BEGINNER) Offset.Zero else Offset(2*unit,2*unit)
                for(a in arrows) drawArrow(a,origin,unit,mode.tint,0f,unit*.78f,Path(),Path())
            }
        }
    }
}

@Composable
fun Home(game:Game, start:(Int)->Unit, browse:(Mode)->Unit, settings:()->Unit) {
    val resume=game.homeLevel
    val level=game.levels.first { it.id==resume }
    val label=when {
        level.special -> "Shapes · ${level.shape}"
        level.kids || level.id<0 -> level.title
        else -> "${level.mode?.label} · ${level.title}"
    }
    val action=when {
        game.attempts[level.id]?.won==true -> "Replay"
        game.attempts[level.id]?.over==true -> "Try again"
        level.id in game.attempts -> "Continue"
        else -> "Play"
    }
    Column(Modifier.widthIn(max=540.dp).fillMaxSize().verticalScroll(rememberScrollState())
        .padding(horizontal=20.dp,vertical=16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            ZigwispBadge(44.dp)
            Spacer(Modifier.width(11.dp))
            BrandName(30.sp)
            Spacer(Modifier.weight(1f))
            IconButton(settings,modifier=Modifier.background(Soft,CircleShape)
                .semantics { contentDescription="Settings" }) { Glyph("Settings",Ink,23.dp) }
        }
        Spacer(Modifier.height(20.dp))
        Surface(onClick={start(level.id)},shape=RoundedCornerShape(26.dp),color=Blue) {
            Row(Modifier.fillMaxWidth().background(Brush.linearGradient(
                listOf(Color(0xFF144FCB),Color(0xFF277BFA),Color(0xFF358AFF))))
                .padding(start=21.dp,end=12.dp,top=16.dp,bottom=16.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1.55f)) {
                    Text(label,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    val n=game.attempts[level.id]?.takeUnless { it.over }?.active?.size ?: level.ids.size
                    Text(if(n==1) "1 arrow left" else "$n arrows left",color=Color.White,fontSize=14.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.background(Color.White,CircleShape).padding(horizontal=18.dp,vertical=10.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Text(action,color=Ink,fontWeight=FontWeight.Bold,fontSize=16.sp)
                        Spacer(Modifier.width(8.dp))
                        Glyph("Next",Blue,16.dp)
                    }
                }
                RouteArt(Modifier.weight(1f).height(126.dp))
            }
        }
        Text("Choose a mode",color=Ink,fontWeight=FontWeight.Bold,fontSize=21.sp,
            modifier=Modifier.padding(top=23.dp,bottom=12.dp))
        for (mode in Mode.entries) {
            val count=game.completed.count { it in mode.ids }
            val total=mode.ids.count()
            Surface(onClick={browse(mode)},color=Color.White,shape=RoundedCornerShape(20.dp),
                border=BorderStroke(1.dp,Color(0xFFE1E9F6))) {
                Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=12.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    ModeBadge(mode)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(mode.label,Modifier.weight(1f),color=Ink,fontSize=17.sp,fontWeight=FontWeight.Bold)
                            Text("$count / $total",color=Slate,fontSize=14.sp,
                                modifier=Modifier.clearAndSetSemantics { contentDescription="$count of $total cleared" })
                        }
                        Spacer(Modifier.height(7.dp))
                        Box(Modifier.fillMaxWidth().height(5.dp).background(Soft,CircleShape)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(count.toFloat()/total).background(mode.tint,CircleShape))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Glyph("Next",Slate,17.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        TextButton(onClick={start(-1)},modifier=Modifier.align(Alignment.CenterHorizontally)) {
            Glyph("Hint",Blue,20.dp)
            Spacer(Modifier.width(6.dp))
            Text("Practice puzzles",fontSize=16.sp)
        }
    }
}
