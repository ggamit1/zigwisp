package com.advika.arrowpuzzle

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

@Composable fun EditorButton(onClick:()->Unit) {
    TextButton(onClick=onClick) { Text("Level editor") }
}

private data class Draft(val w:Int=8,val h:Int=10,val lines:List<List<Cell>> = emptyList(),val pen:List<Cell> = emptyList()) {
    fun arrows()=lines.mapIndexed { index, points -> Arrow(('A'+index).toString(),points) }
    fun level():Puzzle {
        require(pen.isEmpty()) { "Finish the blue arrow first." }
        return Puzzle(0,w,h,"Custom",arrows())
    }
    fun json()=JSONObject().apply {
        put("id",0); put("difficulty","Custom"); put("width",w); put("height",h)
        put("paths",JSONObject().apply {
            arrows().forEach { a -> put(a.id,JSONArray(a.points.map { listOf(it.x,it.y) })) }
        })
    }
}

@Composable fun Editor(close:()->Unit, play:(Puzzle)->Unit) {
    val context=LocalContext.current
    val cache=remember { context.getSharedPreferences("draft",Context.MODE_PRIVATE) }
    var draft by remember {
        val saved=cache.getString("json",null)
        mutableStateOf(if(saved==null) Draft() else {
            val obj=JSONObject(saved)
            val paths=obj.getJSONObject("paths")
            fun line(points:JSONArray) = List(points.length()) { i ->
                val cell=points.getJSONArray(i)
                Cell(cell.getInt(0),cell.getInt(1))
            }
            Draft(obj.getInt("width"),obj.getInt("height"),paths.keys().asSequence().sorted()
                .map { line(paths.getJSONArray(it)) }.toList(),line(obj.getJSONArray("pen")))
        })
    }
    var message by remember { mutableStateOf("Tap a tail, corners and a head. Then press Finish.") }
    var clear by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val scope=rememberCoroutineScope()
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri!=null) scope.launch {
            val json=JSONArray().put(draft.json()).toString(2)
            message=withContext(Dispatchers.IO) {
                runCatching {
                    checkNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(json) }
                    "Level exported."
                }.getOrElse { "Export failed. Choose another location." }
            }
        }
    }
    fun update(next:Draft) {
        draft=next
        message=if(next.pen.isEmpty()) "Tap a dot to start a new path." else "Tap the next corner or head."
        val json=next.json().put("pen",JSONArray(next.pen.map { listOf(it.x,it.y) }))
        cache.edit().putString("json",json.toString()).apply()
    }
    fun validate(action:(Puzzle)->Unit) {
        try {
            val level=draft.level()
            val exits=level.ids.count { level.blocker(it,level.ids)==null }
            message="Solvable  ·  $exits open  ·  ${level.ids.size} total"
            action(level)
        } catch (e:IllegalArgumentException) { message=e.message.orEmpty() }
    }
    fun add(cell: Cell) {
        val path=draft.pen
        if (draft.lines.size>=26) { message="This board has 26 arrows.";return }
        val start=path.lastOrNull()
        if (start!=null && (cell==start || (start.x!=cell.x && start.y!=cell.y))) {
            message="Pick a different dot in the same row or column."
            return
        }
        val next=path+cell
        val occupied=draft.arrows().flatMap { it.cells }.toSet()
        val cells=if (start==null) next else Arrow("*",next).cells
        if (cells.any { it in occupied } || cells.distinct().size!=cells.size) {
            message="Arrows cannot overlap.";return
        }
        update(draft.copy(pen=next))
    }
    val spacing=minOf(size.width/(draft.w+1f),size.height/(draft.h+1f))
    val origin=Offset((size.width-spacing*(draft.w-1))/2,(size.height-spacing*(draft.h-1))/2)
    Column(Modifier.widthIn(max=650.dp).fillMaxSize().padding(horizontal=10.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=close) { Text("Back") }
            Text("Level editor",Modifier.weight(1f),fontSize=20.sp,fontWeight=FontWeight.Bold)
            TextButton(onClick={clear=true}) { Text("Clear") }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            val unlocked=draft.pen.isEmpty() && draft.lines.isEmpty()
            TextButton(enabled=unlocked && draft.w>4,onClick={update(Draft(draft.w-1,draft.h-1))}) {Text("Smaller")}
            Text("${draft.w} × ${draft.h}",color=Ink)
            TextButton(enabled=unlocked && draft.w<16,onClick={update(Draft(draft.w+1,draft.h+1))}) {Text("Larger")}
        }
        Text(message,color=Slate,fontSize=14.sp)
        val dotColor=Slate
        val pathColor=Ink
        val penColor=Blue
        Canvas(Modifier.fillMaxWidth().weight(1f).onSizeChanged {size=it}.pointerInput(draft,size) {
            detectTapGestures { pos ->
                val p=(pos-origin)/spacing
                val cell=Cell(p.x.roundToInt(),p.y.roundToInt())
                if (cell.x in 0 until draft.w && cell.y in 0 until draft.h) add(cell)
            }
        }) {
            if(spacing<=0) return@Canvas
            for(x in 0 until draft.w) for(y in 0 until draft.h)
                drawCircle(dotColor,spacing*.064f,origin+Offset(x*spacing,y*spacing))
            val line=Path();val triangle=Path()
            draft.arrows().forEach { drawArrow(it,origin,spacing,pathColor,0f,spacing*.14f,line,triangle) }
            if(draft.pen.size==1) with(draft.pen.first()) {drawCircle(penColor,spacing*.17f,origin+Offset(x*spacing,y*spacing))}
            if(draft.pen.size>1) drawArrow(Arrow("*",draft.pen),origin,spacing,penColor,0f,spacing*.14f,line,triangle)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            TextButton(enabled=draft.pen.isNotEmpty() || draft.lines.isNotEmpty(),onClick={
                update(if(draft.pen.isNotEmpty()) draft.copy(pen=draft.pen.dropLast(1))
                    else draft.copy(lines=draft.lines.dropLast(1),pen=draft.lines.last()))
            }) {Text("Undo")}
            TextButton(enabled=draft.pen.size>1,onClick={update(draft.copy(pen=draft.pen.reversed()))}) {Text("Reverse")}
            Button(enabled=draft.pen.size>1,onClick={update(draft.copy(lines=draft.lines+listOf(draft.pen),pen=emptyList()))}) {Text("Finish")}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            TextButton(onClick={validate {}}){Text("Validate")}
            TextButton(onClick={validate { export.launch("puzzle.json") }}){Text("Export")}
            Button(onClick={validate(play)}){Text("Play")}
        }
    }
    if (clear) Prompt("Clear draft?","This removes every path in the editor.","Clear",
        {update(Draft(draft.w,draft.h));clear=false},"Cancel",{clear=false})
}
