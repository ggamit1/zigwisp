package com.advika.arrowpuzzle

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

class Motion(val obstruction: Cell?) {
    val progress=Animatable(0f)
}


// The shaped background stays visible as paths leave the board.
private fun silhouette(name:String): Path? = when(name) {
    "Heart" -> Path().apply {
        moveTo(.50f,.143f)
        cubicTo(.335f,-.128f,-.012f,.006f,.013f,.338f)
        cubicTo(.033f,.655f,.334f,.855f,.50f,1f)
        cubicTo(.666f,.855f,.967f,.655f,.987f,.338f)
        cubicTo(1.012f,.006f,.665f,-.128f,.50f,.143f)
        close()
    }
    "Triangle" -> Path().apply {
        moveTo(.5f,0f);lineTo(1f,1f);lineTo(0f,1f);close()
    }
    "Diamond" -> Path().apply {
        moveTo(.5f,0f);lineTo(1f,.5f);lineTo(.5f,1f);lineTo(0f,.5f);close()
    }
    else -> null
}

private fun Cell.vector() = Offset(x.toFloat(),y.toFloat())

internal fun DrawScope.drawArrow(
    arrow: Arrow, origin: Offset, pitch: Float, color: Color,
    travel: Float, stroke: Float, line: Path, triangle: Path
) {
    // Arc length is measured in cells. Once the tail passes the last bend,
    // the entire path becomes a straight segment on the outward ray.
    val dir = arrow.direction.vector()
    val length = arrow.cells.lastIndex
    val head = origin + (arrow.head.vector() + dir * travel) * pitch
    val tail = if (travel>=length) arrow.head.vector()+dir*(travel-length) else {
        val i=travel.toInt()
        val a=arrow.cells[i].vector()
        a+(arrow.cells[i+1].vector()-a)*(travel-i)
    }
    val p=origin+tail*pitch
    line.rewind()
    line.moveTo(p.x,p.y)
    for (i in travel.toInt()+1 until length) {
        val corner=origin+arrow.cells[i].vector()*pitch
        line.lineTo(corner.x,corner.y)
    }
    val base=head-dir*(stroke*1.15f)
    line.lineTo(base.x,base.y)
    drawPath(line,color,style=Stroke(stroke,cap=StrokeCap.Round,join=StrokeJoin.Round))
    val side=Offset(-dir.y,dir.x)*(stroke*1.44f)
    val tip=head+dir*(stroke*1.56f)
    triangle.rewind()
    triangle.moveTo(tip.x,tip.y)
    triangle.lineTo(base.x+side.x,base.y+side.y)
    triangle.lineTo(base.x-side.x,base.y-side.y)
    triangle.close()
    drawPath(triangle,color)
    drawPath(triangle,color,style=Stroke(stroke*.29f,join=StrokeJoin.Round))
}

@Composable
fun Board(
    board: Puzzle, turn: Attempt, options: Options, motions: Map<String,Motion>,
    camera: Camera, hint: String?, pulse: ()->Float, onTap: (String)->Unit, modifier: Modifier
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val entry=remember { Animatable(if (options.reduced || turn.active.size!=board.ids.size) 1f else 0f) }
    LaunchedEffect(Unit) {
        if(entry.value<1f) entry.animateTo(1f,tween(740,easing=LinearEasing))
    }
    var skipEntry by remember { mutableStateOf(false) }
    var pressed by remember(board) { mutableStateOf<String?>(null) }
    val density=LocalDensity.current
    val spacing=minOf(size.width/(board.width+.9f),size.height/(board.height+.8f),with(density){62.dp.toPx()})
    LaunchedEffect(size,spacing) { camera.resize(size,board,spacing) }
    val pitch=spacing*camera.zoom
    val origin=Offset((size.width-(board.width-1)*pitch)/2,(size.height-(board.height-1)*pitch)/2)+camera.pan
    val latestTap by rememberUpdatedState(onTap)
    val active by rememberUpdatedState(turn.active)
    val busy by rememberUpdatedState(turn.over)
    val line=remember { Path() }
    val triangle=remember { Path() }
    val shape=remember(board) { silhouette(board.shape) }
    val stroke = min(pitch*(if(board.kids) .165f else if(board.width>=15) .158f else .144f),with(density){7.dp.toPx()}*camera.zoom) * if(options.contrast) 1.19f else 1f

    val arrowInk=if(options.contrast) {
        if(options.dark) Color.White else Color.Black
    } else Ink
    val gridColor=if(options.contrast) Slate else if(options.dark) Color(0xFF526788) else Color(0xFFCAD5E3)
    val focusColor=if(options.dark) Color(0xFF4DA9FF) else Blue
    val kidsColors=if(options.dark) nightPalette else palette
    Box(modifier.clipToBounds().onSizeChanged { size=it }
        .pointerInput(board,size) {
            awaitEachGesture {
                val down=awaitFirstDown(requireUnconsumed=false)
                // A touch finishes the reveal immediately, even on the first frame.
                skipEntry=true
                val s=spacing*camera.zoom
                if (s<=0f) return@awaitEachGesture
                val center=Offset(size.width/2f,size.height/2f)
                val local=(down.position-center-camera.pan)/s+Offset((board.width-1)/2f,(board.height-1)/2f)
                val radius=touchRadius(s,1.dp.toPx())
                val id=if (busy) null else board.hit(local.x,local.y,radius,active)
                val slop=viewConfiguration.touchSlop * if(camera.zoom>1f) 1f else 1.5f
                pressed=id
                var moved=false
                try {
                    do {
                        val event=awaitPointerEvent()
                        val first=event.changes.first()
                        if (event.changes.size>1 || (first.position-down.position).getDistance()>slop || first.isConsumed) {
                            moved=true
                            pressed=null
                        }
                        if (moved && (event.changes.size>1 || camera.zoom>1f)) {
                            val anchor=event.calculateCentroid(useCurrent=false)
                            if(anchor.isSpecified) camera.gesture(event.calculateZoom(),anchor-center,event.calculatePan())
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (id!=null && !moved && !busy && id in active) latestTap(id)
                } finally { pressed=null }
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            if (pitch<=0f) return@Canvas
            val intro=if(skipEntry) 1f else entry.value
            val shaped=board.shape.isNotBlank() && board.shape!="Maze"
            val theme=when(board.shape) {
                "Heart" -> Pink
                "Tree" -> Teal
                "Triangle" -> focusColor
                else -> Violet
            }
            if(shape!=null) {
                translate(origin.x-.48f*pitch, origin.y-.50f*pitch) {
                    scale(board.width*pitch,board.height*pitch,Offset.Zero) {
                        drawPath(shape,theme.copy(alpha=(if(board.kids) .075f else .049f)*intro))
                        drawPath(shape,theme.copy(alpha=.17f*intro),style=Stroke(.004f,join=StrokeJoin.Round))
                    }
                }
            }
            if (options.dots || (shaped && shape==null)) for (pt in board.grid) {
                val point=origin+pt.vector()*pitch
                if (shaped && shape==null) drawRoundRect(theme.copy(alpha=.061f*intro),
                    point-Offset(pitch*.5f,pitch*.5f),androidx.compose.ui.geometry.Size(pitch,pitch),
                    androidx.compose.ui.geometry.CornerRadius(pitch*.2f))
                if(options.dots) drawCircle((if(shaped && !options.contrast) theme.copy(alpha=.42f) else gridColor),stroke*.43f*intro,point)
            }
            for ((index,a) in board.arrows.withIndex()) {
                val motion=motions[a.id]
                val moving=motion!=null
                val fraction=motion?.progress?.value ?: 0f
                if (!moving && a.id !in turn.active) continue
                val blocked=moving && motion.obstruction!=null
                val focused=hint==a.id && !moving
                var color=when {
                    blocked -> Red
                    focused -> focusColor
                    pressed==a.id -> if(board.kids) Sun else focusColor
                    moving && !board.kids -> focusColor
                    board.kids -> kidsColors[index%kidsColors.size]
                    else -> arrowInk
                }
                val head=origin+a.head.vector()*pitch
                val dir=a.direction.vector()
                if (intro<1f) {
                    val delay=.38f*a.head.y/board.height+.16f*(index%5)/4f
                    val reveal=((intro-delay)/.46f).coerceIn(0f,1f)
                    if (reveal<=0f) continue
                    if(reveal<1f) {
                        val length=(1-(1-reveal)*(1-reveal))*a.cells.lastIndex
                        val segment=min(length.toInt(),a.cells.lastIndex-1)
                        val previous=a.cells[segment].vector()
                        val d=a.cells[segment+1].vector()-previous
                        val point=origin+(previous+d*(length-segment))*pitch
                        line.rewind()
                        val start=origin+a.cells.first().vector()*pitch
                        line.moveTo(start.x,start.y)
                        for (i in 1..segment) {
                            val v=origin+a.cells[i].vector()*pitch
                            line.lineTo(v.x,v.y)
                        }
                        line.lineTo(point.x,point.y)
                        drawPath(line,color,style=Stroke(stroke,cap=StrokeCap.Round,join=StrokeJoin.Round))
                        drawCircle(if(board.kids) Sun else focusColor,stroke*.95f,point)
                        if(reveal<.62f) continue
                        color=color.copy(alpha=(reveal-.62f)/.38f)
                    }
                }
                var travel=0f
                var shift=Offset.Zero
                if (moving && !blocked) {
                    if (options.reduced) color=color.copy(alpha=1-fraction)
                    else {
                        val edge=when {
                            dir.x>0 -> size.width-head.x
                            dir.x<0 -> head.x
                            dir.y>0 -> size.height-head.y
                            else -> head.y
                        }
                        val t=fraction
                        travel=(a.cells.size+max(0f,edge)/pitch)*t
                        drawArrow(a,origin,pitch,color.copy(alpha=.17f*(1-t)),0f,stroke,line,triangle)
                        sparkles(head,pitch,t,color,board.kids)
                    }
                }
                if (blocked) {
                    val impact=origin+motion.obstruction.vector()*pitch
                    if (!options.reduced) {
                        shift=dir*(sin(fraction*PI*2.4).toFloat()*(1-fraction)*.31f*pitch)
                        drawCircle(Red.copy(alpha=.2f*(1-fraction)),pitch*(.25f+fraction*.5f),impact)
                    }
                    drawLine(Red.copy(alpha=.65f),head,impact,stroke*.52f,
                        pathEffect=PathEffect.dashPathEffect(floatArrayOf(stroke,stroke)))
                    drawCircle(Red,stroke*2,impact,style=Stroke(stroke*.52f))
                }
                if (focused) {
                    val glow=pulse()
                    drawCircle(focusColor.copy(alpha=.13f),stroke*(2.7f+.65f*glow),head)
                    drawCircle(focusColor.copy(alpha=.65f),stroke*(2.7f+.65f*glow),head,style=Stroke(stroke*.34f))
                }
                if (pressed==a.id || focused) drawArrow(a,origin,pitch,color.copy(alpha=.19f),0f,stroke*1.85f,line,triangle)
                drawArrow(a,origin+shift,pitch,color,travel,stroke,line,triangle)
            }
        }
        // Virtual buttons expose the line actions without intercepting board touches.
        if (pitch>0f) board.arrows.filter { it.id in turn.active }.forEach { a ->
            val pos=origin+a.head.vector()*pitch
            val d=min(pitch,with(density){48.dp.toPx()})
            Box(Modifier.offset { IntOffset((pos.x-d/2).roundToInt(),(pos.y-d/2).roundToInt()) }
                .size(with(density){d.toDp()}).semantics {
                    role=Role.Button
                    contentDescription="Arrow ${a.id}, row ${a.head.y+1}, column ${a.head.x+1}, points ${a.heading}"
                    stateDescription=when {
                        hint==a.id -> "Suggested exit"
                        board.blocker(a.id,turn.active)==null -> "Clear"
                        else -> "Blocked"
                    }
                    onClick("Send arrow") { if (!busy) latestTap(a.id); true }
                })
        }
    }
}
