package com.advika.arrowpuzzle

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

private val groups=listOf("Animal friends","Wildlife","Adventurers","Sky & nature","Sweet treats")

@Composable
fun ProfileButton(profile: PlayerProfile, open: ()->Unit) {
    Row(Modifier.clip(CircleShape).background(Soft).clickable(role=Role.Button,onClick=open)
        .semantics { contentDescription="Edit profile, ${profile.avatar.label} avatar" }
        .padding(start=6.dp,end=14.dp,top=5.dp,bottom=5.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        AvatarArt(profile.avatar,40.dp)
        Text(profile.name,Modifier.widthIn(max=174.dp),color=Ink,maxLines=1,overflow=TextOverflow.Ellipsis,
            fontWeight=FontWeight.SemiBold,fontSize=16.sp)
        Glyph("Next",Slate,15.dp)
    }
}

@Composable
fun ProfileScreen(game: Game, back: ()->Unit, save:(PlayerProfile)->Unit) {
    var name by rememberSaveable { mutableStateOf(game.profile.name) }
    var avatar by rememberSaveable { mutableStateOf(game.profile.avatar) }
    val focus=LocalFocusManager.current
    val colors=MaterialTheme.colorScheme
    Column(Modifier.widthIn(max=570.dp).fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),
            verticalAlignment=Alignment.CenterVertically) {
            IconButton(back,Modifier.semantics { contentDescription="Cancel profile changes" }) { Glyph("Back") }
            Text("Profile",Modifier.weight(1f),fontSize=24.sp,fontWeight=FontWeight.Bold,color=Ink)
            Button(onClick={save(PlayerProfile(name.trim(),avatar))},enabled=name.isNotBlank()) {
                Text("Save",fontWeight=FontWeight.Bold)
            }
        }
        LazyVerticalGrid(columns=GridCells.Adaptive(58.dp),modifier=Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),
            contentPadding=PaddingValues(start=20.dp,end=20.dp,top=6.dp,bottom=24.dp)) {
            item(span={ GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                    AvatarArt(avatar,80.dp)
                    OutlinedTextField(value=name,onValueChange={
                        if(it.codePointCount(0,it.length)<=PlayerProfile.MAX_NAME) name=it
                    },singleLine=true,modifier=Modifier.weight(1f),label={ Text("Display name") },
                        supportingText={ Text(if(name.isBlank()) "Enter a display name" else "Saved on this device") },
                        isError=name.isBlank(),shape=RoundedCornerShape(16.dp),
                        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),
                        keyboardActions=KeyboardActions(onDone={focus.clearFocus()}))
                }
            }
            item(span={ GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().background(Soft,RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly) {
                    for ((count,title) in listOf(game.completed.size to "Puzzles cleared",game.perfect.size to "Perfect clears")) {
                        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(count.toString(),fontSize=22.sp,color=Ink,fontWeight=FontWeight.Bold)
                            Text(title,fontSize=13.sp,color=Slate)
                        }
                    }
                }
            }
            item(span={ GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().padding(top=14.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text("Choose an avatar",Modifier.weight(1f),color=Ink,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Text(avatar.label,color=Blue,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                }
            }
            Avatar.entries.chunked(10).forEachIndexed { index,group ->
                item(span={ GridItemSpan(maxLineSpan) }) {
                    Text(groups[index],Modifier.padding(top=8.dp).semantics { heading() },
                        fontSize=15.sp,color=Slate,fontWeight=FontWeight.SemiBold)
                }
                items(group,key={it.name}) { item ->
                    val chosen=item==avatar
                    BoxWithConstraints(Modifier.aspectRatio(1f)
                        .then(if(chosen) Modifier.border(3.dp,Blue,CircleShape) else Modifier)
                        .clip(CircleShape).selectable(chosen,role=Role.RadioButton) {
                            focus.clearFocus()
                            avatar=item
                        }.semantics { contentDescription=item.label },
                        contentAlignment=Alignment.Center) {
                        AvatarArt(item,maxWidth-10.dp)
                        if(chosen) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)
                            .size(18.dp).background(Blue,CircleShape),contentAlignment=Alignment.Center) {
                            Glyph("Check",colors.onPrimary,13.dp)
                        }
                    }
                }
            }
        }
    }
}
