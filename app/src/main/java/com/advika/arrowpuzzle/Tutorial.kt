package com.advika.arrowpuzzle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

enum class Lesson(val arrow: String, val title: String, val instruction: String) {
    EXIT("C","Find a clear exit","Tap anywhere on the blue arrow. Its tip points up, so it can slide out."),
    BLOCKER("B","Look straight ahead","The top arrow is free now. Tap it to send it right. A blocked arrow costs a heart."),
    CLEAR("A","Clear the board","Tap the last arrow to finish. Use Hint if you get stuck on another level.")
}

val Game.lesson: Lesson? get() = if(tutorial && board.id==Mode.CHALLENGE.ids.first() && !attempt.over)
    Lesson.entries.firstOrNull { it.arrow in attempt.active } else null

@Composable
fun TutorialCard(step: Lesson, compact: Boolean, skip: ()->Unit) {
    Surface(color=androidx.compose.ui.graphics.Color.Transparent,shape=RoundedCornerShape(22.dp),
        modifier=Modifier.padding(horizontal=18.dp,vertical=if(compact) 2.dp else 14.dp).fillMaxWidth().glass(22.dp,raised=true)
            .semantics { liveRegion=LiveRegionMode.Polite }) {
        Column(Modifier.padding(horizontal=16.dp,vertical=if(compact) 2.dp else 10.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Tutorial  ${step.ordinal+1} / ${Lesson.entries.size}",Modifier.weight(1f),
                    color=Blue,fontWeight=FontWeight.Bold,fontSize=15.sp)
                TextButton(onClick=skip) { Text("Skip tutorial") }
            }
            if(!compact) Text(step.title,fontSize=21.sp,fontWeight=FontWeight.Bold,color=Ink)
            Text(step.instruction,Modifier.padding(top=3.dp,bottom=8.dp),fontSize=if(compact) 14.sp else 16.sp,
                lineHeight=if(compact) 18.sp else 22.sp,color=Slate)
        }
    }
}
