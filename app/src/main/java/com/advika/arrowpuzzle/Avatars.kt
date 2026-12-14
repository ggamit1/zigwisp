package com.advika.arrowpuzzle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp
import kotlin.math.*

// Names are stable save keys. The order only controls the gallery layout.
enum class Avatar {
    Fox, Panda, Bunny, Cat, Puppy, Bear, Tiger, Lion, Koala, Wolf,
    Deer, Mouse, Monkey, Pig, Frog, Penguin, Owl, Duck, Chick, Seal,
    Unicorn, Dragon, Yeti, Monster, Alien, Robot, Ghost, Ninja, Astronaut, Pirate,
    Sun, Moon, Earth, Saturn, Star, Cloud, Flame, Droplet, Flower, Cactus,
    Apple, Orange, Strawberry, Pineapple, Watermelon, Avocado, Donut, Cupcake, IceCream, Mushroom;

    val label get() = if(this==IceCream) "Ice cream" else name
}

private val backdrops=listOf(0xFFBDE9FF,0xFFFFD7AB,0xFFDDCEFF,0xFFB5F2DE,0xFFFFD4E3,
    0xFFFBE8A9,0xFFC7DEFF,0xFFFACCE7,0xFFB3F0F4,0xFFE0E5FF).map { Color(it) }
private val charcoal=Color(0xFF20233F)
private val cream=Color(0xFFFFF4D8)
private val orange=Color(0xFFFF8639)
private val cocoa=Color(0xFFAD623C)
private val caramel=Color(0xFFEBAB65)
private val lilac=Color(0xFF9D74EB)
private val mint=Color(0xFF44C79E)
private val coral=Color(0xFFFF5872)
private val rose=Color(0xFFFF9DB7)
private val lemon=Color(0xFFFFD64D)
private val sky=Color(0xFF58B4F8)
private val grey=Color(0xFF8596AD)
private val snow=Color.White

@Composable
fun AvatarArt(avatar: Avatar, size: Dp) {
    Canvas(Modifier.size(size)) {
        scale(this.size.minDimension/100f,pivot=Offset.Zero) {
            val bg=backdrops[avatar.ordinal%backdrops.size]
            drawCircle(Brush.verticalGradient(listOf(lerp(bg,snow,.38f),bg),0f,100f),50f,Offset(50f,50f))
            dot(14,35,3,snow)
            dot(84,69,3,snow)
            oval(50,83,24,4,charcoal.copy(alpha=.09f))
            portrait(avatar)
        }
    }
}

private fun DrawScope.dot(x:Int,y:Int,r:Int,c:Color) =
    drawCircle(c,r.toFloat(),Offset(x.toFloat(),y.toFloat()))
private fun DrawScope.oval(x:Int,y:Int,w:Int,h:Int,c:Color) =
    drawOval(c,Offset((x-w).toFloat(),(y-h).toFloat()),Size(2f*w,2f*h))
private fun DrawScope.box(x:Int,y:Int,w:Int,h:Int,r:Int,c:Color) =
    drawRoundRect(c,Offset(x.toFloat(),y.toFloat()),Size(w.toFloat(),h.toFloat()),CornerRadius(r.toFloat()))
private fun DrawScope.line(x:Int,y:Int,u:Int,v:Int,c:Color,width:Float=3f) =
    drawLine(c,Offset(x.toFloat(),y.toFloat()),Offset(u.toFloat(),v.toFloat()),width,StrokeCap.Round)
private fun DrawScope.poly(c:Color,vararg points:Int) {
    val path=Path()
    path.moveTo(points[0].toFloat(),points[1].toFloat())
    for(i in 2 until points.size step 2) path.lineTo(points[i].toFloat(),points[i+1].toFloat())
    path.close()
    drawPath(path,c)
}

private fun DrawScope.eyes(y:Int,gap:Int=13,light:Boolean=false) {
    for(x in listOf(50-gap,50+gap)) {
        oval(x,y,4,5,if(light) snow else charcoal)
        if(!light) dot(x-1,y-2,1,snow)
        oval(if(x<50) x-4 else x+4,y+7,4,2,coral.copy(alpha=.58f))
    }
}

private fun DrawScope.smile(y:Int=54,gap:Int=13) {
    eyes(y,gap)
    drawArc(charcoal,15f,150f,false,Offset(45f,y+2f),Size(10f,9f),style=Stroke(2.8f,cap=StrokeCap.Round))
}

private fun DrawScope.portrait(a: Avatar) {
    fun ears(c:Color,round:Boolean=false) {
        for(x in listOf(27,73)) {
            if(round) {
                dot(x,34,12,c)
                dot(x,34,7,rose)
            } else {
                val s=if(x<50) 1 else -1
                poly(c,x-6*s,44,x-5*s,16,x+17*s,32)
                poly(rose,x-2*s,36,x-s,24,x+10*s,33)
            }
        }
    }
    fun muzzle() {
        oval(50,65,14,10,cream)
        line(50,64,50,69,charcoal,2f)
        oval(50,62,5,3,charcoal)
        line(50,68,46,70,charcoal,2f)
        line(50,68,54,70,charcoal,2f)
    }
    when(a) {
        Avatar.Fox,Avatar.Wolf -> {
            val c=if(a==Avatar.Fox) orange else grey
            ears(c)
            oval(50,53,32,28,c)
            poly(cream,16,49,38,58,50,65,62,58,84,49,74,69,50,82,26,69)
            eyes(51)
            oval(50,66,6,4,charcoal)
        }
        Avatar.Bear,Avatar.Panda,Avatar.Mouse,Avatar.Koala -> {
            val c=when(a) { Avatar.Bear->cocoa; Avatar.Panda->snow; Avatar.Mouse->Color(0xFFB0A5CD); else->grey }
            val panda=a==Avatar.Panda
            if(a==Avatar.Koala || a==Avatar.Mouse) for(x in listOf(24,76)) {
                dot(x,38,16,c); dot(x,38,10,if(a==Avatar.Mouse) rose else cream)
            } else ears(if(panda) charcoal else c,true)
            oval(50,55,29,26,c)
            if(panda) for(x in listOf(37,63)) oval(x,54,9,10,charcoal)
            eyes(54,13,panda)
            when(a) {
                Avatar.Koala -> oval(50,60,6,9,charcoal)
                Avatar.Mouse -> { dot(50,62,4,coral); box(47,67,6,6,2,snow) }
                else -> muzzle()
            }
        }
        Avatar.Bunny -> {
            for(x in listOf(37,63)) {
                oval(x,32,10,23,snow); oval(x,30,5,15,rose)
            }
            oval(50,59,28,23,snow); eyes(56); oval(50,63,4,3,rose)
        }
        Avatar.Cat,Avatar.Tiger,Avatar.Lion -> {
            val c=when(a) { Avatar.Cat->cream; Avatar.Tiger->orange; else->lemon }
            if(a==Avatar.Lion) repeat(10) {
                rotate(it*36f,Offset(50f,52f)) { dot(50,26,12,orange) }
            }
            ears(c,a!=Avatar.Cat)
            oval(50,54,30,26,c)
            if(a!=Avatar.Lion) for(x in listOf(42,50,58)) {
                poly(if(a==Avatar.Tiger) charcoal else caramel,x-4,30,x+4,30,x,if(x==50) 43 else 39)
            }
            eyes(53); muzzle()
            if(a!=Avatar.Lion) for(s in listOf(-1,1)) for(d in listOf(-1,1))
                line(50+s*21,62+d*2,50+s*34,62+d*5,charcoal,2f)
        }
        Avatar.Puppy -> {
            oval(50,54,29,27,cream)
            for(x in listOf(22,78)) oval(x,45,10,20,cocoa)
            oval(37,50,10,12,caramel); eyes(53); box(46,68,8,10,4,coral); muzzle()
        }
        Avatar.Deer -> {
            for(s in listOf(-1,1)) {
                line(50+12*s,37,50+21*s,16,cocoa,5f)
                line(50+17*s,26,50+29*s,23,cocoa,5f)
                oval(50+26*s,42,10,7,caramel)
            }
            oval(50,56,26,26,caramel)
            for(x in listOf(42,50,58)) dot(x,if(x==50) 37 else 41,2,cream)
            eyes(55); muzzle(); dot(50,63,4,coral)
        }
        Avatar.Monkey -> {
            ears(cocoa,true); dot(50,52,31,cocoa)
            for(x in listOf(38,62)) dot(x,52,15,caramel)
            oval(50,65,21,13,caramel); smile(53)
        }
        Avatar.Pig -> {
            ears(rose); oval(50,55,31,26,rose); eyes(50)
            oval(50,64,13,9,coral); for(x in listOf(45,55)) oval(x,64,2,4,charcoal)
        }
        Avatar.Frog -> {
            oval(50,57,33,23,mint)
            for(x in listOf(34,66)) { dot(x,39,15,mint); dot(x,39,10,snow) }
            eyes(39,16)
            drawArc(charcoal,10f,160f,false,Offset(37f,51f),Size(26f,15f),style=Stroke(3f,cap=StrokeCap.Round))
        }
        Avatar.Penguin,Avatar.Owl,Avatar.Duck,Avatar.Chick -> {
            val c=when(a) { Avatar.Owl->cocoa; Avatar.Penguin->charcoal; Avatar.Duck->snow; else->lemon }
            if(a==Avatar.Owl) ears(c)
            if(a==Avatar.Chick) { line(50,34,41,19,orange,6f); line(50,34,55,16,orange,6f) }
            oval(50,53,30,29,c)
            if(a==Avatar.Penguin || a==Avatar.Owl) {
                for(x in listOf(38,62)) dot(x,51,14,cream)
                if(a==Avatar.Penguin) oval(50,64,24,15,cream)
            }
            eyes(51,12)
            if(a==Avatar.Duck) oval(50,64,14,6,orange) else poly(orange,42,59,58,59,50,69)
        }
        Avatar.Seal -> {
            oval(50,56,32,25,snow); eyes(52); muzzle()
            for(x in listOf(28,72)) { dot(x,63,2,grey); dot(x+4,67,1,grey) }
        }
        Avatar.Unicorn -> {
            ears(snow); oval(50,55,28,27,snow)
            for(i in 0..3) dot(32+i*11,34,9,listOf(sky,lilac,rose,lemon)[i])
            poly(lemon,42,35,50,9,58,35)
            line(47,25,53,22,orange,2f); eyes(53)
            oval(50,67,14,8,rose); for(x in listOf(44,56)) dot(x,66,2,coral)
        }
        Avatar.Dragon,Avatar.Yeti,Avatar.Monster -> {
            val c=when(a) { Avatar.Yeti->snow; Avatar.Dragon->mint; else->lilac }
            for(x in listOf(30,70)) poly(lemon,x-8,36,x,14,x+8,36)
            if(a==Avatar.Dragon) { ears(mint); poly(orange,40,34,50,15,60,34) }
            box(19,28,62,52,21,c)
            if(a==Avatar.Yeti) oval(50,56,24,19,sky)
            if(a==Avatar.Monster) {
                dot(50,47,13,snow); dot(50,47,8,charcoal); dot(47,44,3,snow)
            } else eyes(50)
            oval(50,66,12,6,charcoal)
            for(x in listOf(43,57)) poly(snow,x-3,61,x+3,61,x,67)
        }
        Avatar.Alien -> {
            for(x in listOf(33,67)) { line(x,37,x,20,mint,4f); dot(x,20,6,lilac) }
            oval(50,54,32,26,mint); smile(53,14)
            for(x in listOf(36,64)) { oval(x,52,7,9,charcoal); dot(x-2,49,2,snow) }
        }
        Avatar.Robot,Avatar.Astronaut,Avatar.Ninja -> {
            if(a==Avatar.Robot) { line(50,30,50,18,charcoal); dot(50,17,6,coral) }
            if(a!=Avatar.Ninja) box(12,43,76,19,6,sky)
            if(a==Avatar.Robot) box(19,28,62,51,13,snow)
            else dot(50,51,33,if(a==Avatar.Ninja) charcoal else snow)
            if(a==Avatar.Ninja) {
                box(17,34,66,10,4,coral);box(25,46,50,17,8,cream); eyes(54)
            } else {
                box(25,36,50,34,14,charcoal); eyes(52,12,true)
                if(a==Avatar.Astronaut) line(34,43,44,41,sky)
                else line(45,62,55,62,mint)
            }
        }
        Avatar.Ghost -> {
            box(23,21,54,58,25,snow); for(x in listOf(32,50,68)) dot(x,72,9,snow)
            for(x in listOf(21,79)) dot(x,56,8,snow)
            smile(48)
        }
        Avatar.Pirate -> {
            dot(50,52,30,caramel); eyes(54)
            line(34,39,75,62,charcoal,4f); dot(62,54,10,charcoal)
            box(20,23,60,19,9,coral); dot(77,38,7,coral)
            box(38,65,24,6,3,cocoa)
        }
        else -> drawBadge(a)
    }
}

private fun DrawScope.drawBadge(a: Avatar) {
    fun rays(n:Int,inner:Int,outer:Int,c:Color) {
        val points=IntArray(n*4)
        for(i in 0 until n*2) {
            val angle=i*PI/n-PI/2
            val r=if(i%2==0) outer else inner
            points[2*i]=(50+cos(angle)*r).roundToInt()
            points[2*i+1]=(52+sin(angle)*r).roundToInt()
        }
        poly(c,*points)
    }
    when(a) {
        Avatar.Sun -> { rays(12,28,39,orange); dot(50,52,27,lemon); smile(49) }
        Avatar.Moon -> {
            val moon=Path().apply {
                moveTo(65f,17f); cubicTo(33f,19f,39f,65f,83f,57f)
                cubicTo(72f,93f,17f,85f,17f,49f); cubicTo(17f,24f,39f,10f,65f,17f)
            }
            drawPath(moon,lemon)
            dot(32,47,4,charcoal); oval(34,54,5,2,rose)
            dot(64,35,5,snow);dot(76,42,3,snow)
        }
        Avatar.Earth -> {
            dot(50,51,32,sky)
            poly(mint,24,33,36,23,51,20,51,30,43,35,41,42,28,41)
            poly(mint,67,26,78,38,81,48,71,47,60,39)
            poly(mint,29,60,43,65,40,79,27,71)
            poly(mint,58,70,74,60,74,71,62,80)
            smile(51)
        }
        Avatar.Saturn -> {
            dot(50,50,29,lilac)
            rotate(-18f,Offset(50f,50f)) {
                drawArc(orange,164f,212f,false,Offset(9f,40f),Size(82f,20f),style=Stroke(6f))
                dot(50,50,29,lilac)
                drawArc(lemon,-16f,212f,false,Offset(9f,40f),Size(82f,20f),style=Stroke(6f,cap=StrokeCap.Round))
            }
            smile(42,10)
        }
        Avatar.Star -> { rays(5,23,40,lemon); smile(50,10) }
        Avatar.Cloud -> {
            for(x in listOf(35,50,65)) line(x,70,x-3,78,sky,5f)
            for(x in listOf(32,68)) dot(x,52,18,snow)
            dot(49,42,22,snow);box(30,44,40,26,5,snow); smile(49)
        }
        Avatar.Flame,Avatar.Droplet -> {
            val fire=a==Avatar.Flame
            if(fire) {
                poly(orange,19,56,22,32,34,40,48,10,67,40,78,30,81,56)
                oval(50,54,31,28,orange); dot(50,60,20,lemon)
            } else {
                poly(sky,25,44,50,13,75,44); dot(50,55,28,sky)
                line(35,42,40,36,snow,4f)
            }
            smile(55,11)
        }
        Avatar.Flower -> {
            repeat(8) { rotate(it*45f,Offset(50f,51f)) { dot(50,27,13,coral) } }
            dot(50,51,21,lemon); smile(48,9)
        }
        Avatar.Cactus -> {
            box(31,19,38,60,18,mint)
            for(x in listOf(21,79)) box(x-6,40,12,24,6,mint)
            box(16,56,68,11,6,mint); box(29,69,42,14,4,orange)
            dot(59,25,9,coral); dot(59,25,4,lemon); smile(48,9)
        }
        Avatar.Apple,Avatar.Orange,Avatar.Strawberry -> {
            val c=if(a==Avatar.Orange) orange else coral
            if(a==Avatar.Orange) dot(50,55,28,c)
            else {
                for(x in listOf(38,62)) dot(x,46,19,c)
                if(a==Avatar.Apple) for(x in listOf(40,60)) oval(x,58,19,23,c)
                else {
                    poly(c,20,52,80,52,55,81,45,81)
                    for(x in listOf(32,44,56,68)) dot(x,40,2,cream)
                    dot(50,76,7,c)
                }
            }
            line(50,33,49,19,cocoa,4f)
            rotate(-32f,Offset(59f,21f)) { oval(59,21,11,5,mint) }
            smile(54)
        }
        Avatar.Pineapple -> {
            poly(mint,44,39,27,17,44,24,50,10,56,24,73,17,56,39)
            box(25,31,50,53,19,lemon)
            for(x in listOf(40,50,60)) for(y in listOf(40,73)) {
                line(x-3,y-2,x,y,orange,2f); line(x+3,y-2,x,y,orange,2f)
            }
            smile(54,11)
        }
        Avatar.Watermelon -> {
            drawArc(mint,0f,180f,true,Offset(11f,-2f),Size(78f,82f))
            drawArc(cream,0f,180f,true,Offset(15f,4f),Size(70f,70f))
            drawArc(coral,0f,180f,true,Offset(18f,7f),Size(64f,64f))
            for(x in listOf(28,50,72)) dot(x,45,2,charcoal)
            smile(53,12)
        }
        Avatar.Avocado -> {
            oval(50,52,26,34,mint); oval(50,52,21,30,Color(0xFFDEEF8D))
            dot(50,67,11,cocoa); dot(46,63,3,caramel); smile(42,10)
        }
        Avatar.Donut -> {
            dot(50,52,32,caramel); dot(50,49,30,rose); dot(50,44,10,cocoa)
            dot(50,46,8,backdrops[a.ordinal%backdrops.size])
            for(x in listOf(33,44,55,66)) line(x,31,x+3,35,if(x%2==0) sky else cream)
            smile(58,14)
        }
        Avatar.Cupcake,Avatar.IceCream -> {
            if(a==Avatar.Cupcake) poly(lilac,23,55,77,55,70,81,30,81)
            else poly(caramel,26,51,74,51,50,88)
            dot(50,42,23,rose)
            for(x in listOf(30,50,70)) dot(x,52,10,rose)
            dot(50,21,7,coral); smile(43,11)
        }
        Avatar.Mushroom -> {
            box(29,39,42,43,14,cream)
            drawArc(coral,180f,180f,true,Offset(14f,20f),Size(72f,60f))
            box(14,44,72,9,4,coral)
            for(x in listOf(29,50,71)) dot(x,if(x==50) 32 else 41,6,snow)
            smile(63,10)
        }
        else -> error("Missing avatar art for $a")
    }
}
