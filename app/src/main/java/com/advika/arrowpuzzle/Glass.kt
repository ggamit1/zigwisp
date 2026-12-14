package com.advika.arrowpuzzle

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.*

private data class GlassScene(val wallpaper: ImageBitmap, val viewport: IntSize, val options: Options)
private val LocalScene = staticCompositionLocalOf<GlassScene?> { null }

// Rasterize the waves once per viewport and theme. Every lens samples this one
// texture, so scrolling and board animations never redraw the vector artwork.
@Composable
fun GlassBackdrop(options: Options, panel: Panel?, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val viewport=IntSize(constraints.maxWidth,constraints.maxHeight)
        val density=LocalDensity.current
        val scene=if(options.contrast || viewport.width==0 || viewport.height==0) null else {
            val image=remember(viewport,density,options.dark) {
                val scale=(1280f/maxOf(viewport.width,viewport.height)).coerceAtMost(1f)
                val width=(viewport.width*scale).toInt().coerceAtLeast(1)
                val height=(viewport.height*scale).toInt().coerceAtLeast(1)
                ImageBitmap(width,height).also { bitmap ->
                    CanvasDrawScope().draw(Density(density.density*scale),LayoutDirection.Ltr,
                        Canvas(bitmap),IntSize(width,height).toSize()) { drawWaves(options.dark) }
                }
            }
            // Keep the play area quiet and the controls colourful, including under system bars.
            val paper=Paper
            val wash=when(panel) {
                Panel.PLAY,Panel.SETTINGS,Panel.RESET -> Brush.verticalGradient(
                    0f to paper.copy(.42f),.21f to paper.copy(.93f),.79f to paper.copy(.93f),1f to paper.copy(.35f))
                Panel.LEVELS,Panel.PROFILE,Panel.EDITOR -> SolidColor(paper.copy(if(options.dark) .36f else .27f))
                else -> null
            }
            Canvas(Modifier.matchParentSize()) {
                drawImage(image,dstSize=viewport)
                if(wash!=null) drawRect(wash)
            }
            remember(image,options) { GlassScene(image,viewport,options) }
        }
        CompositionLocalProvider(LocalScene provides scene) {
            Box(Modifier.fillMaxSize().safeDrawingPadding(),contentAlignment=Alignment.Center,content=content)
        }
    }
}

private fun DrawScope.drawWaves(dark:Boolean) {
    val w=size.width
    val h=size.height
    val white=Color.White
    fun tone(day:Long,night:Long)=Color(if(dark) night else day)
    drawRect(Brush.linearGradient(listOf(tone(0xFFB8E9FF,0xFF082B57),
        tone(0xFFE6ECFF,0xFF131F46),tone(0xFFC7D6FF,0xFF25215D))))
    fun glow(x:Float,y:Float,r:Float,c:Color) {
        drawRect(Brush.radialGradient(listOf(c,c.copy(alpha=0f)),Offset(w*x,h*y),size.minDimension*r))
    }
    glow(.54f,.21f,.74f,tone(0xFFFDFDFF,0xFF112343))
    glow(1f,.31f,.72f,tone(0xFFBBA1FF,0xFF5533A8))
    glow(.05f,.63f,.83f,tone(0xFF89E8FF,0xFF005489))
    glow(.69f,.92f,.69f,tone(0xFFECCBFF,0xFF492080))

    // Overlapping sheets with a concentrated highlight along each crest.
    fun wave(top:Float, left:Float, right:Float, depth:Float, a:Color,b:Color) {
        val edge=Path().apply {
            moveTo(-.1f*w,h*left)
            cubicTo(.34f*w,(left+depth)*h,.72f*w,(right-depth)*h,1.1f*w,h*right)
        }
        val sheet=Path().apply {
            addPath(edge)
            lineTo(1.1f*w,top*h)
            lineTo(-.1f*w,top*h)
            close()
        }
        val start=Offset(w*.12f,h*left)
        val end=Offset(w*.88f,h*right)
        drawPath(sheet,Brush.linearGradient(listOf(a,b),start,end))
        val light=Brush.linearGradient(listOf(white.copy(.08f),white.copy(if(dark) .52f else .92f),
            white.copy(.06f),white.copy(.65f)),start,end)
        clipPath(sheet) {
            for(i in 1..9) drawPath(edge,light,alpha=.075f,style=Stroke(i*i*.7f.dp.toPx()))
        }
        drawPath(edge,light,style=Stroke(1.dp.toPx()))
    }
    wave(0f,.29f,-.05f,-.22f,tone(0x9D55B9FF,0x96354AD5),tone(0x44ABBCFF,0x8D1CD3EB))
    wave(0f,.19f,-.09f,.04f,tone(0x9AF1FEFF,0x5804BFD9),tone(0xB56CD7FA,0x77304BA0))
    wave(1f,.66f,.20f,.22f,tone(0x64FFFFFF,0x461977CF),tone(0x737E92F5,0x62428AFE))
    wave(1f,.86f,.54f,-.21f,tone(0xDF58D7FF,0xA20491C9),tone(0x9AAD89FF,0x885636BF))
    wave(1f,1.04f,.71f,-.25f,tone(0xB76B89FE,0xBF213799),tone(0xADE5F6FF,0xB701345A))
    wave(1f,1.05f,.84f,.04f,tone(0xA667F6F1,0xA622358A),tone(0xA637C6FB,0x9E007FC2))
    glow(.75f,.79f,.42f,tone(0x78FDFFFF,0x650A61BE))
}

// Light bends inward at the rim. Clip the magnified wallpaper independently of
// the content so text, tap targets and board geometry stay at their original size.
@Composable
fun Modifier.glass(radius:Dp=50.dp, tint:Color=Color.Transparent, primary:Boolean=false,
                   raised:Boolean=false, dialog:Boolean=false):Modifier {
    val scene=LocalScene.current
    val shape=RoundedCornerShape(radius)
    if(scene==null) {
        return clip(shape).background(if(primary) Color(0xFF164FBF) else CardColor)
            .border(1.dp,Outline,shape)
    }
    val dark=scene.options.dark
    val position=remember { mutableStateOf(Offset.Zero) }
    val shadowColor=if(dark) Color.Black else Color(0xFF264580)
    val base=if(dark) Color(0xFF0B1B3D) else Color.White
    val light=Color.White
    val refract=raised && !dialog
    return then(if(raised) Modifier.shadow(10.dp,shape,clip=false,ambientColor=shadowColor,spotColor=shadowColor) else Modifier)
        .clip(shape)
        .then(if(refract) Modifier.onGloballyPositioned { position.value=it.positionInRoot() } else Modifier)
        .drawWithCache {
            val fill=when {
                primary -> Brush.linearGradient(listOf(Color(0xF11F35A8),Color(0xDB1457D9),Color(0xA30C91E4)))
                dialog -> Brush.linearGradient(if(dark) listOf(Color(0xFF223B63),Color(0xFC101E38),Color(0xFF20315A))
                    else listOf(Color(0xFFF9FFFF),Color(0xF5EBF4FF),Color(0xFFF4EEFF)))
                else -> Brush.linearGradient(listOf(base.copy(if(dark) .59f else .75f),
                    base.copy(if(dark) .48f else .45f),base.copy(if(dark) .65f else .64f)))
            }
            val glint=Brush.verticalGradient(0f to light.copy(if(primary || dark) .26f else .6f),
                .085f to light.copy(.035f), .56f to light.copy(0f), .93f to light.copy(.02f),
                1f to light.copy(if(dark) .11f else .36f))
            val rim=Brush.linearGradient(0f to light.copy(.98f),.22f to light.copy(if(dark) .25f else .74f),
                .5f to Color(0x5082BAFF),.79f to light.copy(if(dark) .18f else .56f),1f to light.copy(.9f))
            val outline=shape.createOutline(size,layoutDirection,this)
            onDrawBehind {
                if(refract) {
                    val p=position.value
                    scale(1.16f,1.16f,center) {
                        translate(-p.x,-p.y) { drawImage(scene.wallpaper,dstSize=scene.viewport) }
                    }
                }
                drawRect(fill)
                if(tint.alpha>0f) drawRect(tint)
                drawRect(glint)
                drawOutline(outline,rim,style=Stroke(if(raised) 3.dp.toPx() else 2.dp.toPx()))
            }
        }
}

@Composable
fun GlassCard(onClick:()->Unit, modifier:Modifier=Modifier, primary:Boolean=false,
              radius:Dp=28.dp, tint:Color=Color.Transparent, content:@Composable ()->Unit) {
    val interaction=remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced=LocalScene.current?.options?.reduced!=false
    val compression=animateFloatAsState(if(pressed && !reduced) 1f else 0f,
        spring(dampingRatio=.68f,stiffness=530f),label="Glass press")
    Surface(onClick=onClick,interactionSource=interaction,color=Color.Transparent,
        shape=RoundedCornerShape(radius),modifier=modifier.graphicsLayer {
            scaleX=1f-.018f*compression.value
            scaleY=1f-.045f*compression.value
        }.glass(radius,tint,primary,raised=true),content=content)
}
