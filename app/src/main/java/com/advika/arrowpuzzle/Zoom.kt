package com.advika.arrowpuzzle

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlinx.coroutines.*

@Stable class Camera {
    var zoom by mutableFloatStateOf(1f)
        private set
    var pan by mutableStateOf(Offset.Zero)
        private set
    private var window=IntSize.Zero
    private var extent=Offset.Zero
    private var animation:Job?=null

    fun resize(size:IntSize, board:Puzzle, pitch:Float) {
        window=size
        extent=Offset((board.width+.7f)*pitch,(board.height+.7f)*pitch)
        move(zoom,pan)
    }
    private fun move(value:Float, point:Offset) {
        zoom=value.coerceIn(1f,5f)
        val x=max(0f,extent.x*zoom-window.width)/2
        val y=max(0f,extent.y*zoom-window.height)/2
        pan=if (zoom==1f) Offset.Zero else Offset(point.x.coerceIn(-x,x),point.y.coerceIn(-y,y))
    }
    fun gesture(factor:Float,anchor:Offset,drag:Offset) {
        animation?.cancel()
        val z=(zoom*factor).coerceIn(1f,5f)
        move(z,anchor+(pan-anchor)*(z/zoom)+drag)
    }
    fun adjust(target:Float, scope:CoroutineScope, reduced:Boolean) {
        animation?.cancel()
        val start=zoom
        val offset=pan
        val end=target.coerceIn(1f,5f)
        if(reduced) move(end,offset*(end/start))
        else animation=scope.launch {
            animate(start,end,animationSpec=tween(210)) { value,_ -> move(value,offset*(value/start)) }
        }
    }
}

@Composable fun ZoomControls(camera:Camera, reduced:Boolean, compact:Boolean) {
    val scope=rememberCoroutineScope()
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.height(if(compact) 48.dp else 58.dp).background(Color.White,RoundedCornerShape(50))
            .border(1.dp,Color(0xFFDBE7FB),RoundedCornerShape(50)),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={camera.adjust(camera.zoom-.5f,scope,reduced)},enabled=camera.zoom>1.001f,
                modifier=Modifier.semantics {contentDescription="Zoom out"}) {
                Text("−",fontSize=26.sp,color=if(camera.zoom>1.001f) Blue else Color(0xFFB6C5DE))
            }
            Box(Modifier.size(50.dp,48.dp).clickable { camera.adjust(1f,scope,reduced) }
                .semantics {contentDescription="Fit puzzle"},contentAlignment=Alignment.Center) {
                Text("${(camera.zoom*100).roundToInt()}%",fontWeight=FontWeight.Bold,fontSize=14.sp,color=Ink)
            }
            IconButton(onClick={camera.adjust(camera.zoom+.5f,scope,reduced)},enabled=camera.zoom<4.999f,
                modifier=Modifier.semantics {contentDescription="Zoom in"}) {
                Text("+",fontSize=26.sp,color=if(camera.zoom<4.999f) Blue else Color(0xFFB6C5DE))
            }
        }
        if(!compact) Text("Zoom",Modifier.padding(top=9.dp),color=Slate,fontSize=14.sp,fontWeight=FontWeight.Medium)
    }
}
