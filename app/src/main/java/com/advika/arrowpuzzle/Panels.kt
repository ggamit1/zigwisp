package com.advika.arrowpuzzle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog

@Composable
fun Prompt(title: String, body: String, primary: String, confirm: ()->Unit, secondary: String,
           cancel: ()->Unit, dismiss: ()->Unit=cancel) {
    AlertDialog(onDismissRequest=dismiss,containerColor=Paper,
        title={ Text(title,fontWeight=FontWeight.Bold,color=Ink) },
        text={ Text(body,color=Slate,fontSize=16.sp) },
        confirmButton={Button(onClick=confirm){ Text(primary) }},
        dismissButton={ TextButton(onClick=cancel){Text(secondary)} })
}

@Composable
fun Settings(o: Options, change:(Options)->Unit, close:()->Unit, restart:(()->Unit)?, practice:(()->Unit)?) {
    Dialog(onDismissRequest=close) {
        Surface(Modifier.glass(28.dp,dialog=true),shape=RoundedCornerShape(28.dp),color=Color.Transparent) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                Text("Settings",fontWeight=FontWeight.Bold,fontSize=23.sp,color=Ink)
                Spacer(Modifier.height(8.dp))
                @Composable fun Option(label:String, value:Boolean, update:(Boolean)->Unit) {
                    Row(Modifier.fillMaxWidth().heightIn(min=50.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(label,Modifier.weight(1f),color=Ink,fontSize=16.sp)
                        Switch(value,update,Modifier.semantics { contentDescription=label })
                    }
                }
                Option("Dark mode",o.dark){ change(o.copy(dark=it)) }
                Option("Sound",o.sound){ change(o.copy(sound=it)) }
                Option("Haptics",o.haptics){ change(o.copy(haptics=it)) }
                Option("Reduce motion",o.reduced){ change(o.copy(reduced=it)) }
                Option("High contrast",o.contrast){ change(o.copy(contrast=it)) }
                HorizontalDivider(Modifier.padding(vertical=10.dp),color=Soft)
                Text("Tap a line to send it out in the direction of its tip. A blocked exit costs one heart except in Kids. Pinch or use + and − to zoom. Tap the percentage to fit.",color=Slate,fontSize=14.sp)
                var policy by rememberSaveable { mutableStateOf(false) }
                TextButton(onClick={policy=true}) { Text("Privacy policy") }
                if (policy) {
                    AlertDialog(onDismissRequest={policy=false},
                        title={ Text(stringResource(R.string.privacy_title)) },
                        text={ Text(stringResource(R.string.privacy_text), Modifier.verticalScroll(rememberScrollState())) },
                        confirmButton={ TextButton(onClick={policy=false}) { Text("Close") } })
                }
                var info by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                    if(practice!=null) TextButton(onClick=practice) {Text("Practice puzzles")}
                    TextButton(onClick={ info=!info }) { Text(if (info) "Hide info" else "About") }
                }
                if (info) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        ZigwispBadge(30.dp)
                        BrandName(19.sp)
                        Text(BuildConfig.VERSION_NAME,color=Slate,fontSize=14.sp)
                    }
                    Text("Built with Kotlin and Jetpack Compose. Original puzzles and sounds. Progress and preferences stay on this device. The game has no ads, analytics or account.",color=Slate,fontSize=13.sp)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    if(restart!=null) TextButton(onClick=restart) { Text("Restart") }
                    Button(onClick=close) { Text("Done") }
                }
            }
        }
    }
}

@Composable
fun Levels(game:Game, mode:Mode, choose:(Int)->Unit, edit:()->Unit, shapes:()->Unit, close:()->Unit) {
    val range=mode.ids
    val doneCount=game.completed.count { it in range }
    val resume=game.resume(mode)
    val colors=if(game.options.dark) nightPalette else palette
    val boards=remember(game.levels,mode) {
        val byId=game.levels.associateBy { it.id }
        range.map { byId.getValue(it) }
    }
    var expanded by rememberSaveable(resume) {
        mutableStateOf(boards.first { it.id==resume }.difficulty)
    }
    LazyColumn(Modifier.widthIn(max=560.dp).fillMaxSize(),
        contentPadding=PaddingValues(horizontal=22.dp,vertical=14.dp)) {
        item {
            Row(verticalAlignment=Alignment.CenterVertically) {
                IconButton(onClick=close,modifier=Modifier.glass().semantics {
                    contentDescription=if(mode==Mode.SHAPES) "Back to Challenge" else "Back to home"
                }) { Glyph("Back") }
                Text(mode.label,fontWeight=FontWeight.Bold,fontSize=25.sp,color=Ink,modifier=Modifier.weight(1f).padding(start=10.dp))
                Text("$doneCount of ${range.size}",fontWeight=FontWeight.SemiBold,color=Slate)
            }
            LinearProgressIndicator(progress={doneCount.toFloat()/range.size},
                modifier=Modifier.fillMaxWidth().padding(vertical=16.dp),color=Blue,trackColor=Soft)
        }
        if(mode==Mode.KIDS || mode==Mode.SHAPES) {
            item {
                Text(if(mode==Mode.KIDS) "Colorful paths, free hints and unlimited tries." else "Pick any shape. Every board is open.",
                    fontSize=15.sp,color=Slate,modifier=Modifier.padding(bottom=14.dp))
            }
            items(boards.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth().padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    pair.forEach { level ->
                        val tint=colors[(level.id%100-1)%colors.size]
                        GlassCard(onClick={choose(level.id)},radius=24.dp,modifier=Modifier.weight(1f),
                            tint=tint.copy(alpha=.055f)) {
                            Box {
                                Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    Canvas(Modifier.size(90.dp)) {
                                        val pitch=size.minDimension/(maxOf(level.width,level.height)+1)
                                        val origin=center-Offset(level.width-1f,level.height-1f)*(pitch*.5f)
                                        for(cell in level.grid) {
                                            drawCircle(tint.copy(alpha=.28f),pitch*.55f,origin+Offset(cell.x*pitch,cell.y*pitch))
                                        }
                                        for((index,a) in level.arrows.withIndex()) {
                                            val color=if(level.kids) colors[index%colors.size] else tint
                                            a.points.zipWithNext { u,v ->
                                                drawLine(color,origin+Offset(u.x*pitch,u.y*pitch),
                                                    origin+Offset(v.x*pitch,v.y*pitch),pitch*.55f,StrokeCap.Round)
                                            }
                                        }
                                    }
                                    Text(level.shape,fontWeight=FontWeight.Bold,color=Ink,fontSize=17.sp)
                                    Text("${level.ids.size} arrows",fontSize=13.sp,color=Slate)
                                }
                                if(level.id in game.completed) Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { Glyph("Check",Teal,20.dp) }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassCard(onClick={choose(resume)},modifier=Modifier.fillMaxWidth(),primary=true) {
                    Box(Modifier.heightIn(min=54.dp),contentAlignment=Alignment.Center) {
                        Text("Play level ${mode.number(resume)}",color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
                    TextButton(onClick=shapes) { Text("Shapes (${Mode.SHAPES.ids.size})") }
                    TextButton(onClick={choose(-1)}) { Text("Practice puzzles") }
                }
            }
            val unlocked=mode.number(game.unlocked(mode))
            boards.groupBy { it.difficulty }.forEach { (name,chapter) ->
                val open=expanded==name
                item(key=name) {
                    Row(Modifier.fillMaxWidth().padding(bottom=10.dp).glass(22.dp,raised=true).clickable(role=Role.Button) {
                        expanded=if(open) "" else name
                    }.semantics { stateDescription=if(open) "Expanded" else "Collapsed" }
                        .padding(horizontal=16.dp,vertical=12.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name,fontSize=17.sp,color=if(open) Blue else Ink,fontWeight=FontWeight.Bold)
                            Text("Levels ${chapter.first().number}–${chapter.last().number}",color=Slate,fontSize=13.sp)
                        }
                        Text("${chapter.count { it.id in game.completed }} of ${chapter.size}",color=Slate,fontSize=14.sp)
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.rotate(if(open) 90f else 0f)) { Glyph("Next",Slate,18.dp) }
                    }
                }
                if(open) items(chapter.chunked(5)) { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        row.forEach { level ->
                            val i=level.id
                            val locked=level.number>unlocked
                            val selected=i==resume
                            val done=i in game.completed
                            val bg=if(done && !selected) Teal.copy(alpha=.16f) else Color.Transparent
                            Surface(onClick={choose(i)},enabled=!locked,shape=RoundedCornerShape(15.dp),
                                color=Color.Transparent,modifier=Modifier.weight(1f).height(54.dp).glass(15.dp,bg,primary=selected).semantics {
                                    contentDescription=level.title
                                    stateDescription=when { locked -> "Locked"; i in game.perfect -> "Perfect clear";done -> "Cleared";else -> "Open" }
                                }) {
                                Box(contentAlignment=Alignment.Center) {
                                    Text(level.number.toString(),fontSize=17.sp,fontWeight=FontWeight.Bold,
                                        color=when { selected -> Color.White; locked -> Slate; else -> Ink })
                                    if (locked || done) Box(Modifier.align(Alignment.TopEnd).padding(3.dp)) {
                                        when {
                                            locked -> Glyph("Lock",Slate,12.dp)
                                            i in game.perfect -> Glyph("Heart",Red,12.dp)
                                            else -> Glyph("Check",Slate,12.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally) {
                if(mode==Mode.CHALLENGE) EditorButton(edit)
                Text("Offline play  ·  Progress saved on this device",color=Slate,fontSize=13.sp,
                    textAlign=TextAlign.Center,modifier=Modifier.padding(vertical=12.dp))
            }
        }
    }
}
