package com.advika.arrowpuzzle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

private val routes = listOf(
    Arrow("a",listOf(Cell(0,3),Cell(0,0),Cell(4,0))),
    Arrow("b",listOf(Cell(6,0),Cell(6,4),Cell(4,4),Cell(4,2),Cell(2,2))),
    Arrow("c",listOf(Cell(0,5),Cell(2,5),Cell(2,4))),
    Arrow("d",listOf(Cell(6,6),Cell(1,6)))
)

// A translucent sweep under the route illustration follows the curve of the backdrop.
private fun Modifier.routeReflection() = drawWithCache {
    val w=size.width
    val h=size.height
    val arc=Path().apply {
        moveTo(.15f*w,1.08f*h)
        cubicTo(.82f*w,.88f*h,.52f*w,.12f*h,1.1f*w,.18f*h)
        lineTo(1.1f*w,1.08f*h)
        close()
    }
    val sheen=Brush.linearGradient(listOf(Color.White.copy(.19f),Color.White.copy(0f),Color(0x4465FFEB)),
        start=Offset(w*.59f,h*.39f),end=Offset(w,h))
    val rim=Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(.29f),Color.Transparent))
    onDrawBehind {
        drawPath(arc,sheen)
        drawPath(arc,rim,style=Stroke(1.dp.toPx()))
    }
}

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
private fun ModeCard(game: Game, mode: Mode, open: ()->Unit) {
    val kids=mode==Mode.KIDS
    val tint=if(kids) (if(game.options.dark) Color(0xFFBC99FF) else Violet) else Color(0xFFFF893E)
    val count=game.completed.count { it in mode.ids }
    val total=mode.ids.size
    GlassCard(onClick=open) {
        Row(Modifier.fillMaxWidth().padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(66.dp).glass(21.dp,tint.copy(.17f)),
                contentAlignment=Alignment.Center) {
                if(kids) StarBadge(Sun,46.dp,true)
                else RouteArtBadge(tint)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(mode.label,fontSize=22.sp,fontWeight=FontWeight.Bold,color=Ink)
                Text("$count of $total cleared",color=Slate,fontSize=14.sp)
                Spacer(Modifier.height(9.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).background(Slate.copy(.14f),CircleShape)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(count.toFloat()/total).background(tint,CircleShape))
                }
            }
            Spacer(Modifier.width(14.dp))
            Glyph("Next",Slate,19.dp)
        }
    }
}

@Composable
private fun RouteArtBadge(tint: Color) {
    Canvas(Modifier.size(46.dp)) {
        val unit=size.width/10
        val line=Path()
        val head=Path()
        for (i in listOf(0,1,3)) drawArrow(routes[i],Offset(2*unit,2*unit),unit,tint,0f,unit*.72f,line,head)
    }
}

@Composable
fun Home(game:Game, start:(Int)->Unit, browse:(Mode)->Unit, theme:()->Unit, settings:()->Unit, profile:()->Unit) {
    val resume=game.homeLevel
    val level=game.levels.first { it.id==resume }
    val label=if(level.mode==Mode.CHALLENGE) "Challenge · ${level.title}" else level.title
    val dark=game.options.dark
    Column(Modifier.widthIn(max=540.dp).fillMaxSize().verticalScroll(rememberScrollState())
        .padding(horizontal=20.dp,vertical=20.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.align(Alignment.TopCenter).padding(top=14.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                ZigwispBadge(82.dp)
                Spacer(Modifier.height(9.dp))
                BrandName(37.sp)
                Spacer(Modifier.height(12.dp))
                ProfileButton(game.profile,profile)
            }
            IconButton(theme,modifier=Modifier.align(Alignment.TopStart).glass().semantics {
                contentDescription=if(dark) "Switch to light mode" else "Switch to dark mode"
            }) { Glyph(if(dark) "Sun" else "Moon",if(dark) Sun else Ink,23.dp) }
            IconButton(settings,modifier=Modifier.align(Alignment.TopEnd).glass()
                .semantics { contentDescription="Settings" }) { Glyph("Settings",Ink,23.dp) }
        }
        Spacer(Modifier.height(22.dp))
        GlassCard(onClick={start(resume)},primary=true,radius=32.dp) {
            Row(Modifier.fillMaxWidth().routeReflection()
                .padding(start=21.dp,end=10.dp,top=26.dp,bottom=26.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1.55f)) {
                    Text(label,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    val n=game.attempts[resume]?.takeUnless { it.over }?.active?.size ?: level.ids.size
                    Text(if(n==1) "1 arrow left" else "$n arrows left",color=Color.White,fontSize=15.sp)
                    Spacer(Modifier.height(24.dp))
                    Row(Modifier.glass().background(Color.White.copy(.84f)).padding(horizontal=16.dp,vertical=12.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Text("Continue",color=Navy,fontWeight=FontWeight.Bold,fontSize=16.sp)
                        Spacer(Modifier.width(8.dp))
                        Glyph("Next",Ocean,16.dp)
                    }
                }
                RouteArt(Modifier.weight(1f).height(144.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        ModeCard(game,Mode.CHALLENGE) { browse(Mode.CHALLENGE) }
        Spacer(Modifier.height(14.dp))
        ModeCard(game,Mode.KIDS) { browse(Mode.KIDS) }
    }
}
