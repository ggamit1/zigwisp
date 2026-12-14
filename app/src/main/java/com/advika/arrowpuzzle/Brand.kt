package com.advika.arrowpuzzle

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

@Composable
fun ZigwispBadge(size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(24))) {
        // Match the 72-unit visible viewport of the adaptive Android icon.
        val layer = Modifier.matchParentSize().scale(1.5f)
        Image(painterResource(R.drawable.zigwisp_background), null, layer)
        Image(painterResource(R.drawable.ic_launcher), null, layer)
    }
}

@Composable
fun BrandName(size: TextUnit) {
    Text(stringResource(R.string.app_name), color=Ink, fontSize=size,
        fontWeight=FontWeight.ExtraBold, letterSpacing=(-.04).em)
}
