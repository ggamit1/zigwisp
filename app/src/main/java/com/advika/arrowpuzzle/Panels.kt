package com.advika.arrowpuzzle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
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
fun Settings(o: Options, change:(Options)->Unit, close:()->Unit, restart:()->Unit, practice:(()->Unit)?) {
    Dialog(onDismissRequest=close) {
        Surface(shape=RoundedCornerShape(26.dp),color=Paper) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                Text("Settings",fontWeight=FontWeight.Bold,fontSize=23.sp,color=Ink)
                Spacer(Modifier.height(8.dp))
                @Composable fun Option(label:String, value:Boolean, update:(Boolean)->Unit) {
                    Row(Modifier.fillMaxWidth().heightIn(min=50.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(label,Modifier.weight(1f),color=Ink,fontSize=16.sp)
                        Switch(value,update,Modifier.semantics { contentDescription=label })
                    }
                }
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
                    TextButton(onClick=restart) { Text("Restart") }
                    Button(onClick=close) { Text("Done") }
                }
            }
        }
    }
}

@Composable
fun Levels(game:Game, choose:(Int)->Unit, edit:()->Unit, close:()->Unit) {
    var tab by rememberSaveable { mutableIntStateOf(when {
        game.board.kids -> 2
        game.board.special -> 1
        else -> 0
    }) }
    val range=when(tab) { 1 -> 201..208; 2 -> 101..112; else -> 1..30 }
    val doneCount=game.completed.count { it in range }
    val current=game.current.takeIf { it in 1..30 } ?: game.unlocked
    val resume=if (game.attempts[current]?.won==true && current<30) current+1 else current
    Column(Modifier.widthIn(max=560.dp).fillMaxSize().verticalScroll(rememberScrollState())
        .padding(horizontal=22.dp,vertical=14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=close,modifier=Modifier.semantics { contentDescription="Back to game" }){ Glyph("Back") }
            ZigwispBadge(36.dp)
            Spacer(Modifier.width(9.dp))
            BrandName(25.sp)
            Spacer(Modifier.weight(1f))
            Text("$doneCount of ${range.count()}",fontWeight=FontWeight.SemiBold,color=Slate)
        }
        Row(Modifier.padding(top=8.dp).fillMaxWidth().background(Soft,RoundedCornerShape(22.dp)).padding(4.dp)) {
            listOf("Challenge","Shapes","Kids").forEachIndexed { i,label ->
                Surface(onClick={tab=i},shape=RoundedCornerShape(19.dp),modifier=Modifier.weight(1f),
                    color=if(tab==i) (if(i==2) Violet else Blue) else Color.Transparent) {
                    Text(label,Modifier.padding(vertical=12.dp),color=if(tab==i) Color.White else Slate,
                        fontSize=15.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
                }
            }
        }
        LinearProgressIndicator(progress={doneCount.toFloat()/range.count()},modifier=Modifier.fillMaxWidth().padding(vertical=16.dp),
            color=Blue,trackColor=Soft)
        if(tab!=0) {
            Text(if(tab==2) "Colorful paths, free hints and unlimited tries." else "Pick any shape. Every board is open.",
                fontSize=15.sp,color=Slate,modifier=Modifier.padding(bottom=14.dp))
            game.levels.filter { it.id in range }.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    pair.forEach { level ->
                        val tint=palette[(level.id%100-1)%palette.size]
                        Surface(onClick={choose(level.id)},shape=RoundedCornerShape(20.dp),modifier=Modifier.weight(1f),
                            color=tint.copy(alpha=.075f),border=BorderStroke(1.dp,tint.copy(alpha=.14f))) {
                            Box {
                                Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    Canvas(Modifier.size(90.dp)) {
                                        val pitch=size.minDimension/(maxOf(level.width,level.height)+1)
                                        val origin=center-Offset(level.width-1f,level.height-1f)*(pitch*.5f)
                                        for(cell in level.grid) {
                                            drawCircle(tint.copy(alpha=.28f),pitch*.55f,origin+Offset(cell.x*pitch,cell.y*pitch))
                                        }
                                        for((index,a) in level.arrows.withIndex()) {
                                            val color=if(level.kids) palette[index%palette.size] else tint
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
        Button(onClick={choose(resume)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
            Text("Play level $resume",fontSize=17.sp,fontWeight=FontWeight.Bold)
        }
        listOf("Hard","Expert","Master").forEachIndexed { chapter,name ->
            Text(name,Modifier.padding(top=20.dp,bottom=10.dp),fontSize=17.sp,color=Ink,fontWeight=FontWeight.Bold)
            repeat(2) { r ->
                Row(Modifier.fillMaxWidth().padding(bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    repeat(5) { k ->
                        val i=chapter*10+r*5+k+1
                        val locked=i>game.unlocked
                        val selected=i==resume
                        val done=i in game.completed
                        val bg=when { selected -> Blue; done -> Color(0xFFE3F4F0); else -> Soft }
                        Surface(onClick={choose(i)},enabled=!locked,shape=RoundedCornerShape(15.dp),
                            color=bg,modifier=Modifier.weight(1f).height(54.dp).semantics {
                                contentDescription="Level $i"
                                stateDescription=when { locked -> "Locked"; i in game.perfect -> "Perfect clear";done -> "Cleared";else -> "Open" }
                            }) {
                            Box(contentAlignment=Alignment.Center) {
                                if (locked) Glyph("Lock",Color(0xFFABBAD1),18.dp)
                                else Text(i.toString(),fontSize=17.sp,fontWeight=FontWeight.Bold,
                                    color=if(selected) Color.White else Ink)
                                if (done) Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                                    Glyph(if(i in game.perfect) "Heart" else "Check",if(i in game.perfect) Red else Slate,12.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
            TextButton(onClick={choose(-1)}) { Text("Practice puzzles") }
            EditorButton(edit)
        }
        Text("Offline play  ·  Progress saved on this device",color=Slate,fontSize=13.sp,
            modifier=Modifier.align(Alignment.CenterHorizontally).padding(vertical=12.dp))
    }
}
