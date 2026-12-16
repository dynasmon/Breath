package com.dynasmon.breath

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.time.*
import java.time.format.*
import java.util.Locale

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.animation.core.*
import androidx.compose.ui.tooling.preview.Preview
import kotlin.math.*

private val cream=Color(0xfffff7e7)
private val ink=Color(0xff29383f)
private val amber=Color(0xffef9652)
private val grey=Color(0xff8a8a8c)
private val pink=Color(0xffeb9590)
private fun DrawScope.oval(c:Color,x:Float,y:Float,w:Float,h:Float=w) = drawOval(c,Offset(x-w,y-h),Size(w*2,h*2))
private fun DrawScope.line(c:Color,x:Float,y:Float,a:Float,b:Float,w:Float=1f) =
    drawLine(c,Offset(x,y),Offset(a,b),w,StrokeCap.Round)
private fun DrawScope.poly(c:Color,vararg v:Float) {
    drawPath(Path().apply { moveTo(v[0],v[1]); for(i in 2 until v.size step 2) lineTo(v[i],v[i+1]); close() },c)
}
private fun DrawScope.pet(id:Int,t:Float,joy:Boolean,scarf:Boolean) {
    val fur=listOf(cream,Color.White,Color(0xffaa7655),Color(0xffca9061),Color.White,ink,Color(0xff77b898))[id]
    val tip=listOf(grey,ink,Color(0xff734935),Color(0xff985f43),Color(0xffbed7df),ink,Color(0xff38816b))[id]
    val breath=sin(t*2f+id)*1.3f
    val paw=if(joy) abs(sin(t*5+id))*11 else 0f
    oval(Color(0x33284937),0f,0f,30f,5f)
    if(id!=5) rotate(12f*sin(t*2+id),Offset(14f,-8f)) {
        val tail=Path().apply { moveTo(13f,-8f); cubicTo(37f,-2f,42f,-10f,36f,-24f) }
        drawPath(tail,tip,style=Stroke(10f,cap=StrokeCap.Round))
        if(id<2) for(i in 0..2) line(if(id==0) Color(0xff605c64) else if(i==1) cream else amber,
            32f+i*2,-5f-i*6,29f+i*2,-12f-i*6,3f)
    }
    if(id==6) for(s in listOf(-1,1)) poly(tip,12f*s,-14f,34f*s,-42f,33f*s,-21f)
    oval(fur,0f,-19f,21f,22f+breath)
    oval(cream,0f,-16f,14f,16f)
    if(id==1) oval(amber,13f,-21f,7f,11f)
    if(scarf) line(Color(0xffbc5250),-16f,-27f,15f,-27f,7f)
    for(s in listOf(-1,1)) oval(if(id==5) amber else cream,10f*s,-3f-if(s==1) paw else 0f,8f,5f)
    if(id==2) oval(grey,0f,-10f-paw,8f,5f)
    translate(0f,breath-paw*.3f) {
        rotate(if(joy) 9f*sin(t*5) else 3f*sin(t+id),Offset(0f,-40f)) {
            for(s in listOf(-1,1)) {
                when(id) {
                    2,3 -> oval(tip,17f*s,-55f,7f)
                    5 -> Unit
                    else -> {
                        val y=if(id==4 || id==6) -79f else -69f
                        poly(if(id==1 && s>0) amber else tip,22f*s,-43f,21f*s,y,3f*s,-53f)
                        poly(pink,19f*s,-50f,19f*s,y+6,10f*s,-54f)
                    }
                }
            }
            oval(fur,0f,-42f,25f,20f)
            when(id) {
                0 -> {
                    for(s in listOf(-1,1)) {
                        oval(Color(0xffd1cbbe),11f*s,-44f,10f,9f)
                        line(grey,0f,-54f,6f*s,-59f,2.6f); line(grey,6f*s,-59f,9f*s,-53f,2.6f)
                        line(grey,22f*s,-41f,18f*s,-40f,2f)
                    }
                }
                1 -> {
                    oval(ink,-12f,-48f,12f,12f); oval(amber,12f,-50f,11f,10f)
                    oval(amber,-16f,-39f,6f,5f)
                }
                3 -> oval(tip,0f,-36f,15f,10f)
                5 -> for(s in listOf(-1,1)) oval(cream,9f*s,-40f,12f,14f)
                6 -> for(i in -1..1) oval(cream,i*6f,-53f,2f)
            }
            for(s in listOf(-1,1)) {
                val x=s*10f
                if((t+id*.42f)%4.0f < .18f || joy) drawArc(ink,185f,170f,false,Offset(x-4,-45f),Size(8f,7f),style=Stroke(2f))
                else {
                    oval(if(id==0) Color(0xff428bb0) else ink,x,-42f,3.5f,4.2f)
                    oval(Color.White,x+1,-43.5f,1.2f)
                }
                if(id<2) {
                    oval(Color.White,s*4f,-35f,6f,4f)
                    for(k in 0..1) line(Color(0xff877872),s*15f,-35f+k*2,s*28f,-37f+k*5,.75f)
                }
            }
            poly(if(id==5) amber else if(id<2) pink else ink,-3.5f,-38f,3.5f,-38f,0f,-34f)
            if(id!=5) for(s in listOf(-1,1)) line(ink,0f,-34f,s*3f,-32f,1.2f)
        }
    }
}
@Composable fun Ui.Scene(expanded:Boolean=false,party:Boolean=false) {
    var joy by remember { mutableStateOf(false) }
    LaunchedEffect(joy) { if(joy) { delay(2300); joy=false } }
    Landscape(j,now.hour,joy||party,Modifier.fillMaxWidth().aspectRatio(if(expanded) 1.6f else 2.04f).clip(shape)
        .clickable(onClickLabel=if(expanded) l("Fazer carinho","Pet companion") else "Breath Garden") {
            if(expanded) joy=true else go("garden")
        }.semantics { contentDescription="Breath Garden · "+j.pets.joinToString { j.names[it] } })
}

@Composable fun Landscape(j:Journey,hour:Int,joy:Boolean,modifier:Modifier) {
    val tick=if("still" in j.flags) remember { mutableFloatStateOf(1f) } else
        rememberInfiniteTransition(label="garden").animateFloat(0f,25.13274f,
            infiniteRepeatable(tween(25133,easing=LinearEasing)),label="breeze")
    val night=hour<5 || hour>=19
    val sky=when(hour) {
        in 5..9 -> Color(0xffacdbe2)
        in 10..16 -> Color(0xff91bce5)
        in 17..18 -> Color(0xffe4a38f)
        else -> Color(0xff253e60)
    }
    val weeks=j.memories.count { it.type==Gift.WEEK }
    val n=j.memories.filter { it.type==Gift.DAYS }.maxOfOrNull { it.index } ?: 0
    Canvas(modifier) {
        val t=tick.value
        drawRect(Brush.verticalGradient(listOf(sky,if(night) Color(0xff70849e) else Color(0xfffff1ca))))
        val u=size.width/400f
        withTransform({ translate(0f,size.height*.5f-100*u); scale(u,u,Offset.Zero) }) {
            oval(cream.copy(.25f),285f,44f,36f); oval(if(night) cream else Color(0xffffdf92),285f,44f,24f)
            if(night || joy) repeat(32) { i -> oval(cream,(i*103%400).toFloat(),(i*31%98).toFloat(),1.3f+sin(i+t)*.65f) }
            for(x in listOf(65f,176f,356f)) {
                val y=40f+sin(x)*15
                oval(cream.copy(.58f),x+sin(t*.25f)*4,y,32f,4f); oval(cream.copy(.5f),x-6,y-4,14f,7f)
            }
            oval(Color(0xff86b4a3),60f,164f,190f,94f)
            oval(Color(0xff649b90),358f,171f,208f,98f)
            repeat(26) { i->
                val x=i*17f; val y=86f+12*sin(i*4f)
                poly(Color(0xff4d8a79),x-14,140f,x,y,x+17,140f)
            }
            oval(Color(0xff98bf8a),197f,196f,310f,82f)
            oval(Color(0xffbed696),175f,192f,225f,60f)
            for(x in listOf(6f,388f)+if(n>=7) listOf(327f) else emptyList()) {
                line(Color(0xff996c51),x,140f,x-9,56f,11f)
                for(i in 0..6) oval(if(i%2==0) Color(0xff418166) else Color(0xff58976c),
                    x+33*cos(i*2f),58f+29*sin(i*2f),32f)
                if(n>=90) repeat(7) { oval(amber,x+28*cos(it*2f),58f+25*sin(it*2f),4f) }
            }
            if(n>=14) {
                poly(Color(0xffffce94),58f,97f,110f,97f,110f,134f,58f,134f)
                poly(Color(0xffac5c43),48f,103f,84f,72f,119f,103f)
                oval(Color(0xff764c3b),84f,123f,9f,13f); oval(cream,100f,114f,5f)
            }
            if(n>=30) {
                oval(Color(0xff70baca),333f,152f,77f,17f)
                repeat(3) { oval(amber,313f+it*20+sin(t+it)*7,155f-it*4,6f,2f) }
                if(n>=60) drawArc(Color(0xff9c6444),180f,180f,false,Offset(290f,129f),Size(91f,44f),style=Stroke(8f))
            }
            if(weeks>=2) {
                for(x in listOf(34f,58f)) line(ink,x,62f,x,121f,1.5f)
                line(amber,29f,121f,64f,121f,6f)
            }
            if(weeks>=3 || n>=180) repeat(6) { oval(grey,185f+it*13,178f+it*8,11f,4f) }
            if(weeks>=4) {
                oval(grey,281f,141f,23f,7f); line(Color(0xff92dfea),281f,137f,281f,110f+sin(t)*6,5f)
            }
            poly(Color(0xffcc7959),84f,150f,111f,150f,107f,171f,88f,171f)
            line(Color(0xffa95a44),84f,150f,111f,150f,6f)
            line(Color(0xff387053),98f,149f,98f,133f,3f); oval(Color(0xff4c9261),92f,138f,7f,4f)
            if(n>=1) { oval(pink,98f,130f,8f); oval(cream,98f,130f,3f) }
            j.pets.forEachIndexed { i,id ->
                translate(if(j.pets.size==1) 200f else 156f+i*85f,164f) {
                    scale(if(i==0) -1.14f else 1.06f,if(i==0) 1.14f else 1.06f,Offset.Zero) { pet(id,t,joy,"scarf" in j.flags) }
                }
            }
            if("ball" in j.flags) oval(Color(0xffcf5845),212f+sin(t*2)*28,174f,8f)
            if(n>=3 || joy) repeat(3) {
                val x=128f+it*50+sin(t+it)*15; val y=62f+cos(t*2+it)*11
                for(s in listOf(-1,1)) oval(if(it==1) pink else Color(0xffffd971),x+s*4,y,4.5f,6f)
            }
            repeat(26+minOf(weeks*3,100)) { i->
                val x=(i*73%401).toFloat(); val y=184f+i%7*4
                line(Color(0xff558654),x,y+9,x+sin(i+t)*2,y,2f)
                if(i%3==0 || weeks>0) { oval(if(i%4==0) pink else cream,x,y,4f); oval(amber,x,y,1.8f) }
            }
            repeat(minOf(weeks+j.memories.count { it.party },80)) { i->
                val x=(i*71%360)+25f; val y=(i%4)*7f+14
                line(ink,x,0f,x,y); oval(if(i%2==0) amber else pink,x,y,5f,7f)
            }
            if("rain" in j.flags) repeat(60) { i -> val y=(i*47+t*70)%240; line(cream.copy(.6f),(i*59%400).toFloat(),y,(i*59%400)-3f,y+8) }
            if(joy && night) repeat(18) { i ->
                val x=20f+(i*79%360)+cos(t+i)*6f
                val y=68f+(i*53%105)+sin(t+i)*6f
                oval(Color(0x44fff593),x,y,6f+sin(t+i)*2)
                oval(Color(0xffffef91),x,y,2f)
            }
            if(night) drawRect(Color(0x29213662),Offset(0f,-50f),Size(400f,300f))
        }
    }
}

@Preview(widthDp=360,heightDp=180)
@Preview(widthDp=600,heightDp=300)
@Composable fun GardenPreview() { Landscape(Journey(start=0),9,false,Modifier.fillMaxSize()) }
