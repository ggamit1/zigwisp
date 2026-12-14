package com.advika.arrowpuzzle

import androidx.compose.runtime.Composable

@Composable fun EditorButton(onClick:()->Unit) = Unit
@Composable fun Editor(close:()->Unit, play:(Puzzle)->Unit) = Unit
