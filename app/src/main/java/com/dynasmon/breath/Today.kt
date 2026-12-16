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

@Composable fun Ui.Language() {
    Choices(listOf(l("Sistema","System"),"Português (Brasil)","English (United States)"),listOf("","pt","en").indexOf(j.lang)) { i->
        save { it.copy(lang=listOf("","pt","en")[i]) }
    }
}

@Composable fun Ui.Pets(rename:Boolean) {
    Hint(l("Escolha até dois. O primeiro conduz a conversa.","Pick up to two. The first leads the conversation."))
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        j.names.forEachIndexed { i,n ->
            FilterChip(i in j.pets,{
                val selected=if(i in j.pets) (j.pets-i).ifEmpty { listOf(i) } else (j.pets+i).takeLast(2)
                save { it.copy(pets=selected) }
            },{Text(n)},shape=CircleShape,modifier=Modifier.heightIn(min=48.dp))
        }
    }
    if(rename) j.pets.forEach { i->
        Field(l("Nome","Name"),j.names[i]) { n->save { it.copy(names=it.names.toMutableList().apply { this[i]=n.take(22) }) } }
    }
}
@Composable fun Ui.Welcome() {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var date by rememberSaveable { mutableLongStateOf(today) }
    var lastUse by rememberSaveable { mutableStateOf(false) }
    var lastDay by rememberSaveable { mutableLongStateOf(today) }
    var known by rememberSaveable { mutableStateOf(false) }
    var minute by rememberSaveable { mutableIntStateOf(now.toLocalTime().toSecondOfDay()/60) }
    fun finish() {
        val d=if(j.goal==Goal.DATE) maxOf(today,date) else minOf(today,date)
        val time=if(known) dateTime(lastDay,minute,now.zone) else null
        if(lastUse && known && (time==null || time>System.currentTimeMillis())) {
            say(l("Confira a hora do último uso.","Check your last use time."),false)
            return
        }
        save {
            val data=if(lastUse) it.put(Entry(lastDay,Kind.USE,instant=time,zone=now.zone.id,sessions=0)) else it
            data.copy(ready=true,start=minOf(today,d,data.entries.minOfOrNull(Entry::day) ?: today),
            plan=if(it.goal==Goal.LEARN) null else d,limit=if(it.goal==Goal.REDUCE) it.limit else 0) }
    }
    androidx.activity.compose.BackHandler(step>0) { step-- }
    key(step) {
        Page {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                if(step>0) IconButton({step--}) { Icon(Icons.Rounded.ChevronLeft,l.back) }
                Title("Breath")
                Spacer(Modifier.weight(1f))
                Text("${step+1} / 4")
                TextButton({finish()}) { Text(l("Pular","Skip")) }
            }
            LinearProgressIndicator(progress={ (step+1)/4f },modifier=Modifier.fillMaxWidth())
            if(step<2) Landscape(j,now.hour,false,Modifier.fillMaxWidth().aspectRatio(1.86f).clip(shape))
            when(step) {
                0 -> {
                    Title(l("Um dia de cada vez.","One day at a time."),30)
                    Hint(l("Um jardim para acompanhar sua jornada sem vape. Seus registros ficam neste aparelho.","A garden for your journey away from vaping. Your entries stay on this device."))
                    Language()
                    Field(l("Apelido (opcional)","Nickname (optional)"),j.name) { n-> save { it.copy(name=n.take(30)) } }
                }
                1 -> { Title(l.companions); Pets(false) }
                2 -> {
                    Title(l("Qual é o seu objetivo?","What’s your goal?"))
                    l.goals.forEachIndexed { i,s ->
                        Row(Modifier.fillMaxWidth().clickable { date=today; save { it.copy(goal=Goal.entries[i],limit=if(i==2)4 else 0) } },verticalAlignment=Alignment.CenterVertically) {
                            RadioButton(i==j.goal.ordinal,{ date=today; save { it.copy(goal=Goal.entries[i],limit=if(i==2)4 else 0) } }); Text(s)
                        }
                    }
                    val future=j.goal==Goal.DATE
                    DateField(if(future) l("Parada","Quit date") else l("Início da jornada","Journey start"),date,
                        if(future) today else 0,if(future) today+3650 else today) { date=it }
                    Toggle(l("Registrar último uso","Log last use"),lastUse) {lastUse=it}
                    if(lastUse) {
                        DateField(l("Último uso","Last use"),lastDay) {lastDay=it}
                        Toggle(l("Lembro a hora","I know the time"),known) {known=it}
                        if(known) TimeField(l("Horário","Time"),minute) {minute=it}
                    }
                    if(j.goal==Goal.REDUCE) {
                        Hint(l("Meta inicial de dias sem vape por semana","Initial vape-free days per week"))
                        Choices((3..7).map { "$it / 7" },4-j.limit) { i->save { it.copy(limit=4-i) } }
                    }
                }
                else -> {
                    Title(l("Seu primeiro plano","Your first plan"))
                    Text(l.goals[j.goal.ordinal]+" · "+l.date(date))
                    if(j.goal!=Goal.LEARN) Hint(l("Meta de ${7-j.limit} dias sem vape em 7. A cada semana completa dentro da meta, avance um dia até chegar a 7. Mais de uma sessão no dia excede a meta. É uma regra do jardim, sem valor clínico.","Aim for ${7-j.limit} vape-free days out of 7. Each successful week adds one day up to 7. More than one session in a day exceeds the goal. This is a garden rule, not clinical advice."))
                    Info(l("Quando costuma dar vontade?","When do cravings come up?"),"trigger")
                    Info(l.reason,"reason")
                    Hint(l("Quando vier a vontade, experimente mudar de ambiente por alguns minutos.","When a craving comes, try a change of scenery for a few minutes."))
                }
            }
            Action(if(step==3) l("Abrir meu jardim","Open my garden") else l("Continuar","Continue"),true) { if(step==3) finish() else step++ }
        }
    }
}
@Composable fun Ui.Home() {
    Page {
        val hello=when(now.hour) { in 5..11->l("Bom dia","Good morning"); in 12..17->l("Boa tarde","Good afternoon"); else->l("Boa noite","Good evening") }
        Hint(now.format(DateTimeFormatter.ofPattern("EEEE, d MMM",l.locale)).replaceFirstChar { it.titlecase(l.locale) })
        Title(hello+(if(j.name.isBlank()) "" else ", ${j.name}")+"!")
        Box {
            Scene()
            Row(Modifier.align(Alignment.TopStart).padding(10.dp).background(Color(0xeafffffa),CircleShape).padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                Text("Breath Garden",color=Color(0xff234d3b),fontSize=13.sp,fontWeight=FontWeight.Bold)
                Icon(Icons.Rounded.ChevronRight,null,Modifier.size(16.dp),tint=Color(0xff234d3b))
            }
        }
        val last=h.last
        if(last!=null) {
            val d=last.instant?.let { Duration.between(Instant.ofEpochMilli(it),now.toInstant()).toMinutes().coerceAtLeast(0) }
            Title(if(d==null) l.date(last.day) else (if(last.approximate) "≈ " else "")+"${d/1440} d  ${d/60%24} h  ${d%60} min",24)
            Hint(l("Último uso registrado","Last recorded use")+(if(d!=null) l(" · tempo decorrido"," · elapsed time") else ""))
        } else if(h.free.isNotEmpty()) Title(l("Dias sem vape confirmados","Confirmed vape-free days")+" · "+h.free.size,22)
        else Hint(l("Registre como foi seu dia até agora.","Check in for today so far."))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1.55f)) {
                Action(l.free,icon=Icons.Rounded.CheckCircleOutline,enabled=h.uses(today).isEmpty()) { vm.record(vm.event(Kind.FREE)); saved() }
            }
            OutlinedButton({used()},Modifier.weight(1f).heightIn(min=50.dp),contentPadding=PaddingValues(6.dp)) { Text(l.used) }
        }
        if(h.events(today).any { it.kind==Kind.FREE }) Hint(l("Sem vape até agora. O dia conta quando terminar.","Vape-free so far. Today counts once it ends."))
        h.uses(today).lastOrNull()?.let { e-> Link(l("Detalhes do uso","Use details"),Icons.Rounded.Edit) { go("edit/$today/USE/${e.id}") } }
        Week()
        if(j.rate()>0) Hint(l("Economia estimada","Estimated savings")+" · "+money(j.rate()*h.free.size))
        Title(l("Como você está?","How are you feeling?"),19)
        Choices(l.moods,h.events(today).lastOrNull { it.mood!=null }?.mood ?: -1) { i->
            vm.record(vm.event(Kind.NOTE).copy(mood=i)); saved()
        }
        Text(j.names[j.pets.first()]+" · "+(j.info["reason"]?.takeIf { it.isNotBlank() }?.let { l("Hoje você quer cuidar de","Today you want to focus on")+" $it" } ?: l("Que tal uma pausa para beber água?","How about a water break?")))
        NextRoutine()
        Link(l.routine,Icons.Rounded.Schedule) { go("routine") }
    }
}
@Composable fun Ui.Week() {
    val start=h.currentBlock()
    if(start==null) {
        if(j.plan==null) Action(l("Ativar plano semanal","Enable weekly plan")) { save { it.copy(plan=today) } }
        else Hint(l("Meta a partir de ","Goal starts ")+l.date(j.plan))
        return
    }
    val cap=j.targets[start] ?: j.limit
    Panel {
        Title(l("Meta da semana","Weekly goal"),18)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            for(d in start..start+6) Day(d,false)
        }
        val count=(start..start+6).count { h.status(it)==Status.FREE }
        Text(l("$count de ${7-cap} dias sem vape","$count of ${7-cap} vape-free days"))
        Hint(if(cap==0) l("Meta de zero uso","Zero-use goal") else l("Limite de uma sessão por dia","One session per day at most"))
        Hint(l("Próxima mudança","Up next")+" · "+weekly(j.memories.count { it.type==Gift.WEEK }))
    }
}
fun Ui.weekly(i:Int)=l.list("Margaridas|Balanço|Caminho de pedras|Fonte|Trepadeira|Lanterna|Visitante","Daisies|Swing|Stone path|Fountain|Vine|Lantern|Visitor").getOrNull(i) ?: l("Luz","Light")+" #${i+1}"
