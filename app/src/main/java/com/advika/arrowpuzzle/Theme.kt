package com.advika.arrowpuzzle

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF0D1942)
val Red = Color(0xFFFF455C)
val Ocean = Color(0xFF2278F8)

val DayColors = lightColorScheme(
    primary=Color(0xFF1261DD), onPrimary=Color.White,
    background=Color(0xFFFBFCFF), onBackground=Navy,
    surface=Color.White, onSurface=Navy, onSurfaceVariant=Color(0xFF51617B),
    surfaceVariant=Color(0xFFEDF2F9), outlineVariant=Color(0xFFD9E5F7)
)
val NightColors = darkColorScheme(
    primary=Color(0xFF83BEFF), onPrimary=Color(0xFF082649),
    background=Color(0xFF0D1426), onBackground=Color(0xFFEAF2FF),
    surface=Color(0xFF18233A), onSurface=Color(0xFFEAF2FF),
    surfaceVariant=Color(0xFF22304A), onSurfaceVariant=Color(0xFFB2C3DD),
    outlineVariant=Color(0xFF324565)
)

val Ink @Composable get() = MaterialTheme.colorScheme.onSurface
val Blue @Composable get() = MaterialTheme.colorScheme.primary
val Slate @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val Soft @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val Paper @Composable get() = MaterialTheme.colorScheme.background
val CardColor @Composable get() = MaterialTheme.colorScheme.surface
val Outline @Composable get() = MaterialTheme.colorScheme.outlineVariant
