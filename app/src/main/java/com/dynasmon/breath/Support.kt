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

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import kotlin.math.*

@Composable fun Ui.Support() {
    Page(l.tabs[2],false) {
        Scene()
        Title(l("O que ajudaria agora?","What would help right now?"),22)
        Action(l("Conversar com ","Talk to ")+j.names[j.pets.first()],icon=Icons.Rounded.ChatBubbleOutline) { go("chat") }
        Link(l("Atividades relaxantes","Relaxing activities"),Icons.Rounded.Palette) { go("play") }
        Link(l.library,Icons.Rounded.MenuBook) { go("library") }
        Link(l.types[3],Icons.Rounded.EditNote) { go("edit/$today/NOTE/new") }
        Contact()
    }
}
@Composable fun Ui.Contact() {
    val ctx=LocalContext.current
    val phone=j.info["contact"].orEmpty()
    if(phone.isNotBlank()) Action(l("Ligar para meu contato","Call my support person"),icon=Icons.Rounded.Call) {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL,android.net.Uri.fromParts("tel",phone,null))) }
            .onFailure { say(l("Discador indisponível","Dialer unavailable"),false) }
    }
}

@Composable fun Ui.Pause() {
    var id by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableLongStateOf(0) }
    var seconds by remember { mutableIntStateOf(180) }
    var length by rememberSaveable { mutableIntStateOf(3) }
    var strategy by rememberSaveable { mutableIntStateOf(0) }
    val entry=j.entries.find { it.id==id }
    fun begin() {
        if(entry==null) {
            val e=vm.event(Kind.URGE).copy(strategy=strategy)
            id=e.id; vm.record(e)
        }
    }
    LaunchedEffect(end) {
        while(end>0) {
            seconds=((end-SystemClock.elapsedRealtime()+999)/1000).toInt().coerceAtLeast(0)
            if(seconds==0) {end=-1; break}
            delay(250)
        }
    }
    val hints=l.list("Respire no seu ritmo. Solte o ar devagar, sem prender.|Encontre três cores e perceba dois sons ao redor.|Se for confortável, dê alguns passos.|Experimente beber um pouco de água com canudo.|Gire uma caneta entre os dedos ou dobre um papel.|Que tal ir até a janela ou mudar de cômodo?",
        "Breathe at your own pace. Let the air out gently, without holding it.|Look for three colors and notice two sounds.|If it feels comfortable, take a short walk.|Try sipping some water through a straw.|Roll a pen between your fingers or fold some paper.|Try standing by a window or moving to another room.")
    Page(l("Uma pausa","Take a pause")) {
        if(end<0) {
            Title(l("Como está a vontade?","How’s the craving now?"))
            l.outcomes.forEachIndexed { i,s->Action(s) {
                val e=(entry ?: vm.event(Kind.URGE)).copy(strategy=strategy,outcome=i)
                vm.update(true) { if(i==4) it.put(e).put(vm.event(Kind.USE)) else it.put(e) }
                back(); say(if(i==4) l("Uso registrado. Suas conquistas ficam.","Use logged. You keep your achievements.") else l("Pausa registrada.","Pause saved."),true)
            } }
            Action(l("Tentar outra estratégia","Try another strategy")) { end=0; strategy=(strategy+1)%6 }
        } else {
            if(end==0L) {
                Title(l("Estou aqui com você.","I’m here with you."),25)
                Hint(l("Quer passar alguns minutos comigo?","Would you like to spend a few minutes together?"))
                Choices(listOf("3 min","5 min","10 min"),listOf(3,5,10).indexOf(length)) { length=listOf(3,5,10)[it] }
                Action(l("Começar agora","Start now"),true,Icons.Rounded.PlayArrow) {
                    begin(); seconds=length*60; end=SystemClock.elapsedRealtime()+seconds*1000
                }
            } else {
                val wave=if("still" in j.flags) remember { mutableFloatStateOf(.8f) } else rememberInfiniteTransition(label="breath")
                    .animateFloat(.62f,1f,infiniteRepeatable(tween(4000),RepeatMode.Reverse),label="pace")
                Box(Modifier.fillMaxWidth().height(190.dp),contentAlignment=Alignment.Center) {
                    Canvas(Modifier.size(180.dp)) { repeat(3) { drawCircle(Color(0x4882b89a),size.width*.5f*wave.value*(1-it*.14f)) } }
                    Title("%d:%02d".format(seconds/60,seconds%60),32)
                }
                Action(l("Encerrar pausa","End pause"),true) {end=-1}
            }
            Panel {
                Text(hints[strategy])
                Choices(l.strategies.take(6),strategy) { strategy=it; if(entry!=null) vm.record(entry.copy(strategy=it)) }
            }
            j.info["reason"]?.takeIf { it.isNotBlank() }?.let { Text(l.reason+" · "+it) }
            Link(l("Conversar","Talk"),Icons.Rounded.ChatBubbleOutline) { strategy=6; begin(); go("chat") }
            Link(l("Jogar","Play"),Icons.Rounded.Palette) { strategy=7; begin(); go("play") }
            Contact()
            if(end==0L) Action(l("Registrar como me sinto","Log how I feel")) { begin(); end=-1 }
        }
    }
}

fun intentOf(input:String):Int {
    val s=java.text.Normalizer.normalize(input.lowercase(),java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"),"")
    val groups=listOf("dor no peito|dor toracica|falta de ar|sem ar|nao consigo respirar|desmai|convuls|sangue|chest pain|breathless|shortness of breath|can't breathe|cannot breathe|passed out|seizure|sintomas graves|severe symptoms",
        "goma|adesivo|remedio|medic|dose|patch|gum|treatment","maos|gesto|puxar|hands|gesture|puff","usei|reca|vaped|slip","estress|stress|ansi|anxi","dorm|sleep","vontade|crav")
    return groups.indexOfFirst { Regex(it).containsMatchIn(s) }.let { if(it<0) 7 else it }
}
@Composable fun Ui.Chat() {
    var input by remember { mutableStateOf("") }
    val scope=rememberCoroutineScope()
    var available by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { available=localTopic(null)!=null }
    var answer by rememberSaveable { mutableIntStateOf(-1) }
    var alternate by rememberSaveable { mutableStateOf(false) }
    val responses=l.list("Procure atendimento de urgência local agora. Peça ajuda a alguém por perto.|Converse com um profissional de saúde sobre o seu tratamento.|Experimente tomar água com canudo.|Um uso não apaga o que você já fez. Quer anotar o contexto?|Que som você consegue ouvir agora?|Há algo que você possa deixar para amanhã?|Que tal mudar de ambiente por alguns minutos?|O que está mais difícil neste momento?",
        "Seek local emergency care now. Ask someone nearby for help.|Talk to a health professional about your treatment.|Try sipping water through a straw.|A slip doesn’t erase what you’ve done. Want to note the context?|What sound can you hear right now?|Is there something you can leave until tomorrow?|Could you change your surroundings for a few minutes?|What’s the hardest part right now?")
    Page(j.names[j.pets.first()]) {
        Hint(l("Conversa guiada · offline","Guided conversation · offline"))
        if(available && answer!=0) Flag(l("Usar IA local para identificar o assunto","Use on-device AI for topic detection"),"ai")
        if(answer==0) { Title(responses[0],22); return@Page }
        if("memory" in j.flags && !j.info["memory"].isNullOrEmpty()) Hint(j.info["memory"]!!)
        Panel { Text(if(alternate) l("Que pequena mudança ajudaria você agora?","What small change would help right now?") else responses.getOrElse(answer) { l("Como você está?","How are you doing?") }) }
        Field(l("Escreva aqui","Write here"),input) {input=it}
        Action(l("Responder","Reply"),true,enabled=input.isNotBlank() && !busy) {
            val i=intentOf(input)
            alternate=i==answer && !alternate && i>=2
            answer=i
            if(i==7 && available && "ai" in j.flags) {
                val question=input
                busy=true
                scope.launch {
                    val category=localTopic(question)
                    if(category==null) available=false
                    answer=category ?: i
                    alternate=false
                    busy=false
                }
            }
            if("memory" in j.flags && i!=0) save { it.set("memory",input) }
            input=""
        }
        if(busy) LinearProgressIndicator()
        if(answer==3) Action(l.used) { used() }
        Link(l.help,Icons.Rounded.Air) { go("pause") }
        Flag(l("Lembrar última mensagem","Remember last message"),"memory")
        if(!j.info["memory"].isNullOrEmpty()) Action(l("Apagar memória","Clear memory")) { save {it.set("memory","")} }
    }
}
@Composable fun Ui.Play() {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    val options=l.list("Cultivar|Pedras|Folha|Estrelas|Colorir","Grow|Stones|Leaf|Stars|Color")
    Page(l("Uma coisa de cada vez","One thing at a time")) {
        Choices(options,mode) { mode=it; step=0 }
        val instructions=l.list("Toque para regar a planta|Toque para empilhar uma pedra|Acompanhe a folha com o olhar e toque para avançar|Toque para unir as estrelas|Toque para pintar uma pétala","Tap to water the plant|Tap to stack a stone|Watch the leaf and tap to move it|Tap to connect stars|Tap to color a petal")
        Text(instructions[mode])
        Canvas(Modifier.fillMaxWidth().height(300.dp).clip(shape).background(if(mode==3) Color(0xff253c56) else Color(0xffe1efe3))
            .clickable(onClickLabel=instructions[mode]) { step=(step+1)%10 }) {
            val u=size.minDimension/12
            fun point(i:Int)=center+Offset(cos(i*2.3f)*u*4,sin(i*2.3f)*u*4)
            for(i in 0..8) {
                val c=Color.hsv(i*38f,.54f,.84f)
                when(mode) {
                    0-> if(i<=step) {
                        val p=center+Offset(0f,(4-i)*u)
                        drawLine(Color(0xff32705c),p,p+Offset(0f,u),u*.16f)
                        drawCircle(if(i==8) Color(0xffef9673) else Color(0xff65aa79),u*.66f,p+Offset(if(i%2==0)u*.56f else -u*.56f,0f))
                    }
                    1->drawCircle(Color(0xff849b9b),u*.52f,if(i<step) center+Offset(0f,(4-i)*u) else point(i))
                    2->if(i==step%9) drawOval(Color(0xff408969),point(i),androidx.compose.ui.geometry.Size(u*1.4f,u*.8f))
                    3->{ drawCircle(Color.White,u*.18f,point(i)); if(i<step) drawLine(Color(0xfff5d88a),point(i),point((i+1)%9),4f) }
                    else->drawCircle(if(i<step)c else Color.White,u*1.24f,point(i))
                }
            }
        }
        Action(l("Recomeçar","Start over")) { step=0 }
        Action(l.help,true) { go("pause") }
    }
}
