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

fun Ui.title(m:Memory):String = when(m.type) {
    Gift.WEEK->weekly(j.memories.filter { it.type==Gift.WEEK }.indexOf(m))
    Gift.DAYS->l.list("Primeira flor|Borboletas|Árvore jovem|Cabana|Lago|Ponte|Pomar|Trilha|Mirante","First flower|Butterflies|Sapling|Cabin|Pond|Bridge|Orchard|Trail|Lookout")[gardenDays.indexOf(m.index.toInt())]
    Gift.CARE->l.list("Primeiro registro|Dez registros|Primeiro gatilho|Vontade superada|Estratégia útil|Retomada|Autocuidado","First entry|Ten entries|First trigger|Craving passed|Helpful strategy|Fresh start|Self-care")[m.index.toInt()]
    Gift.PARTY->l.days(m.index.toInt())+l(" sem vape · "," vape-free · ")+l.list("Lótus|Lírio|Íris|Orquídea","Lotus|Lily|Iris|Orchid")[((m.index/30-1)%4).toInt()]+" #${m.index/30}"
    Gift.HALF->l.list("Noite dos vaga-lumes|Festival das estações|Caminho das estrelas|Jardim das memórias","Firefly night|Festival of seasons|Path of stars|Garden of memories").getOrNull((m.index/6-1).toInt()) ?: l("Luzes do jardim","Garden lights")+" #${m.index/6}"
}
fun Ui.reason(m:Memory)=when(m.type) {
    Gift.HALF->"${m.index} "+l("meses de jornada","months on your journey")
    Gift.WEEK->l("Meta da semana de ","Goal for the week of ")+l.date(m.index)
    Gift.CARE->l("Cuidado pessoal","Self-care")
    else->l.days(m.index.toInt())+l(" confirmados sem vape"," confirmed vape-free")
}
@Composable fun Ui.Garden() {
    var details by remember { mutableStateOf<Memory?>(null) }
    var count by rememberSaveable { mutableIntStateOf(15) }
    Page("Breath Garden") {
        Scene(true)
        Hint(l("Toque para fazer carinho.","Tap to pet your companion."))
        Flag(l("Lenços","Scarves"),"scarf")
        Flag(l("Bolinha","Ball"),"ball")
        Flag(l("Chuva","Rain"),"rain")
        if(j.memories.any { it.type==Gift.PARTY }) Info(l("Nome do lago","Pond name"),"pond")
        Link(l.companions,Icons.Rounded.Pets) {go("pets")}
        Title(l("Álbum de lembranças","Memory album"),22)
        if(j.memories.isEmpty()) Hint(l("Sua primeira flor aparece após um dia completo confirmado.","Your first flower appears after one confirmed full day."))
        j.memories.asReversed().take(count).forEach { m->
            Link(title(m),if(m.party) Icons.Rounded.AutoAwesome else Icons.Rounded.Spa) { details=m }
        }
        if(j.memories.size>count) Action(l("Mais","More")) {count+=20}
        details?.let { m->
            AlertDialog(onDismissRequest={details=null},title={Title(title(m),20)},text={Text(l.date(m.day)+" · "+reason(m))},
                confirmButton={TextButton({details=null;if(m.party) go("party/${m.type}-${m.index}")}) {Text(if(m.party) l("Rever","Replay") else "OK")}})
        }
    }
}
@Composable fun Ui.Party(key:String) {
    val group=remember(key) { j.memories.filter { if(key=="auto") it.party && it.seen==Seen.PENDING else "${it.type}-${it.index}"==key } }
    val m=group.lastOrNull { it.type==Gift.HALF } ?: group.lastOrNull() ?: return
    val big=m.type==Gift.HALF
    val letter=l.list("A clareira ficou cheia de luz. Deixei uma lanterna perto do lago.|Guardei as cores das quatro estações nesta árvore.|Liguei as estrelas para lembrar o caminho que você fez.|Cada visita deixa uma história neste pavilhão.",
        "The clearing is full of light. I left a lantern near the pond.|I saved the colors of four seasons in this tree.|I joined the stars to remember the path you took.|Each visit leaves a story in this pavilion.")[((m.index/6+3)%4).toInt()]
    val message=l.list("Podemos ficar aqui em silêncio um pouco.|Olha as folhas dançando!|Escolhi uma pedra lisa para guardar este momento.|A margem do lago é um bom lugar para descansar.|Achei um ponto de luz entre as folhas.|Vamos deslizar até a outra margem?|Uma nova semente brotou enquanto você caminhava.",
        "We can sit here quietly for a while.|Look at those dancing leaves!|I picked a smooth stone to remember this moment.|The pond is a good place to rest.|I found a light between the leaves.|Shall we glide to the other bank?|A new seed sprouted while you were walking.")[j.pets.first()]
    val lines=if(big) listOf(
        l("São ${m.index} meses de jornada desde ","It’s been ${m.index} months since ")+l.date(j.start)+".",
        l("Seu jardim guarda ${j.memories.size} lembranças.","Your garden holds ${j.memories.size} memories."),
        message,
        letter
    ) else listOf(l("Você somou ${m.index} dias sem vape.","You’ve logged ${m.index} vape-free days."),
        if(m.index==30L) l("Que nome você daria ao lago?","What would you call the pond?") else l("Uma nova flor para o seu jardim.","A new flower for your garden."))
    var pos by rememberSaveable { mutableIntStateOf(0) }
    var paused by rememberSaveable { mutableStateOf(false) }
    Narration(lines[pos],paused)
    fun finish(seen:Seen) {
        if(key=="auto") save { it.copy(memories=it.memories.map { x->if(x in group) x.copy(seen=seen) else x }) }
        back()
    }
    androidx.activity.compose.BackHandler { finish(Seen.LATER) }
    LaunchedEffect(paused,pos) {
        if(!paused) { delay(if(big) 6000L else 4000L); if(pos==lines.lastIndex) finish(Seen.SEEN) else pos++ }
    }
    Page {
        Title(title(m))
        if(group.size>1) Text(l("Retrospectiva · ${group.size} festas no álbum","Looking back · ${group.size} celebrations in the album"))
        Landscape(if(paused) j.flag("still",true) else j,if(big) listOf(21,8,22,17)[((m.index/6+3)%4).toInt()] else 9,true,Modifier.fillMaxWidth().aspectRatio(1.6f).clip(shape))
        Panel { Title(j.names[j.pets[pos%j.pets.size]],18); Text(lines[pos]) }
        LinearProgressIndicator(progress={(pos+1f)/lines.size},modifier=Modifier.fillMaxWidth())
        Choices(listOf(if(paused) l("Continuar","Resume") else l("Pausar","Pause"),l("Avançar","Next"),l("Pular","Skip"))) {
            when(it) { 0->paused=!paused; 1->if(pos<lines.lastIndex) pos++ else finish(Seen.SEEN); else->finish(Seen.SEEN) }
        }
        TextButton({finish(Seen.LATER)}) {Text(l("Agora não","Not now"))}
    }
}

@Composable private fun Ui.Narration(text:String,paused:Boolean) {
    if("voice" !in j.flags || "sound" !in j.flags) return
    val ctx=LocalContext.current
    var engine by remember { mutableStateOf<android.speech.tts.TextToSpeech?>(null) }
    DisposableEffect(l.locale) {
        var tts:android.speech.tts.TextToSpeech?=null
        tts=android.speech.tts.TextToSpeech(ctx) { status->
            if(status==android.speech.tts.TextToSpeech.SUCCESS) {
                val local=tts?.voices?.firstOrNull { it.locale==l.locale && !it.isNetworkConnectionRequired }
                if(local!=null && tts?.setVoice(local)==android.speech.tts.TextToSpeech.SUCCESS) engine=tts
            }
        }
        onDispose { engine=null; tts.stop(); tts.shutdown() }
    }
    LaunchedEffect(engine,text,paused) {
        if(paused) engine?.stop()
        else engine?.speak(text,android.speech.tts.TextToSpeech.QUEUE_FLUSH,null,"garden")
    }
}
