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

@Composable fun Ui.Progress() {
    var period by rememberSaveable { mutableIntStateOf(1) }
    val start=maxOf(j.start,today-listOf(7,30,90,365,1000000)[period]+1)
    val done=h.free.filter { it>=start }
    val events=j.entries.filter { it.day in start..today }
    val use=events.filter { it.kind==Kind.USE }
    val urges=events.filter { it.kind==Kind.URGE }
    val used=use.map { it.day }.distinct()
    var best=0; var streak=0; var prev=-2L
    done.forEach { streak=if(it==prev+1) streak+1 else 1; best=maxOf(best,streak); prev=it }
    if(prev!=today-1 || today in used) streak=0
    Page(l.tabs[3],false) {
        Choices(listOf("7 d","30 d","90 d","365 d",l("Tudo","All")),period) { period=it }
        Title(l.days(done.size)+" "+l("sem vape","vape-free"))
        Hint(l("Dias completos confirmados desde ","Full days confirmed since ")+l.date(start))
        val denominator=(today-start).coerceAtLeast(1)
        val counts=listOf(done.size,used.count { it<today },(today-start-done.size-used.count { it<today }).toInt())
        val colors=listOf(Color(0xff82b89a),Color(0xfff5d88a),Color(0xffb4c3ce))
        Panel {
            counts.forEachIndexed { i,v->
                Text(l.list("Confirmados|Com uso|Sem dados","Confirmed|With use|Unknown")[i]+" · $v / ${today-start}")
                LinearProgressIndicator(progress={v.toFloat()/denominator},modifier=Modifier.fillMaxWidth().height(9.dp).clip(shape),color=colors[i],trackColor=cs.background)
            }
            Hint(l("Hoje fica fora até o fim do dia. Lacunas interrompem a sequência.","Today is excluded until it ends. Gaps break a streak."))
            Text(l("Sequência atual · $streak   Recorde · $best","Current streak · $streak   Best · $best"))
        }
        Title(l("Registros até agora","Entries so far"),19)
        Text(l("Sessões de uso","Use sessions")+" · "+(if(use.any {it.sessions!=1}) "≥ " else "")+use.sumOf { maxOf(1,it.sessions) })
        Text(l("Vontades","Cravings")+" · "+urges.size)
        val scores=urges.mapNotNull { it.intensity }
        if(scores.isNotEmpty()) Hint(l("Intensidade média","Average intensity")+" · %.1f / 10 (n=%d)".format(l.locale,scores.average(),scores.size))
        urges.filter { it.strategy!=null && it.outcome!=null }.groupBy { it.strategy!! }.forEach { (k,v) ->
            Hint(l.strategies[k]+" · "+l("melhora","relief")+" ${v.count { it.outcome!!<2 }}/${v.size}")
        }
        Link(l.map,Icons.Rounded.GridView) { go("map") }
        Title(l("Seu jardim","Your garden"),20)
        Text(l("Jornada desde ","Journey since ")+l.date(j.start)+" · "+l.days((today-j.start).toInt()))
        Text(l("Semanas com meta atingida","Weeks meeting goal")+" · "+ j.memories.count { it.type==Gift.WEEK })
        Hint(l("O tempo de jornada inclui os dias com uso. Cada semana completa dentro da meta libera uma mudança permanente.","Journey time includes days with use. Each full week meeting your goal brings a permanent change."))
        j.targets.toSortedMap(reverseOrder()).filter { it.key+7<=today }.entries.take(8).forEach { (d,c)->
            val result=h.block(d,c)
            Link(l.date(d)+" · "+l.list("Em curso|Completar registros|Nova oportunidade|Meta atingida","Open|Complete entries|Fresh start|Goal met")[result.ordinal]+" · ${7-c}/7") { go(if(result==Result.EXCEEDED) "support" else "calendar") }
        }
        if(j.limit>0) {
            Hint(l("Meta mínima para próximas semanas","Minimum target for future weeks"))
            Choices((7-j.limit..7).map { "$it/7" },0) { n->save { it.copy(limit=it.limit-n) } }
        }
        Title(l("Economia estimada","Estimated savings"),20)
        if(j.rate()>0) {
            Text(money(j.rate()*done.size))
            Hint(money(j.rate())+" × "+l.days(done.size))
            val value=j.info["value"].number()
            if(value>0) {
                Text(j.info["saving"].orEmpty()+" · "+money(value))
                LinearProgressIndicator(progress={ (j.rate()*done.size/value).toFloat().coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth())
            }
        }
        Text(l("Gastos registrados","Recorded spending")+" · "+money(events.filter { it.kind==Kind.COST }.sumOf { it.details["0"].number() }))
        Link(l("Configurar custos e meta","Set costs and goal"),Icons.Rounded.Savings) { go("profile") }
    }
}
@Composable fun Ui.Patterns() {
    var type by rememberSaveable { mutableIntStateOf(0) }
    val kind=if(type==0) Kind.URGE else Kind.USE
    val days=(today-13..today)
    val coverage=days.count { h.events(it).isNotEmpty() }
    Page(l.map) {
        Flag(l("Personalizar com meus registros locais","Personalize using local entries"),"insights")
        if("insights" !in j.flags) return@Page
        Choices(listOf(l.types[2],l.types[1]),type) { type=it }
        Text(l("Últimos 14 dias · $coverage com registros","Last 14 days · $coverage with entries"))
        Hint(l("Dias com pelo menos um registro no horário indicado. Horários desconhecidos ficam de fora.","Days with an entry in each time window. Unknown times are excluded."))
        for(r in 0..1) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            repeat(4) { col->
                val hour=(4*r+col)*3
                val count=days.count { d->h.events(d).any { it.kind==kind && it.localTime()?.hour in hour..hour+2 } }
                Column(Modifier.weight(1f).background(cs.primary.copy(alpha=.04f+.36f*count/14),RoundedCornerShape(14.dp)).padding(8.dp)) {
                    Hint("$hour–${hour+3} h"); Title("$count",21)
                }
            }
        }
        val matches=h.patterns(kind)
        if(matches.isEmpty()) Hint(l("Um padrão precisa de registros em pelo menos três dias diferentes.","A pattern needs entries on at least three different days."))
        matches.forEach { (k,v)->
            val tag=when(k.first()) {
                'd'->DayOfWeek.of(k.drop(2).toInt()).getDisplayName(java.time.format.TextStyle.FULL,l.locale)
                'h'->time(k.drop(2).toInt()*60)
                else->k.drop(2)
            }
            Panel {
                Title(tag,19)
                Text(l("${v.size} de $coverage dias com registros. Isso costuma acontecer?","${v.size} of $coverage logged days. Does this happen often?"))
                Choices(l.list("Sim|Às vezes|Não|Não perguntar novamente","Yes|Sometimes|No|Don’t ask again"),j.info["$kind$k"]?.toIntOrNull() ?: -1) { i-> save { it.set("$kind$k","$i") } }
                Link(l.alert,Icons.Rounded.Alarm) { go("alerts") }
            }
        }
    }
}

@Composable fun Ui.NextRoutine() {
    val m=now.hour*60+now.minute
    val next=(0..7).firstNotNullOfOrNull { delta->
        j.routines.filter { it.occurs(today+delta) && (delta>0 || it.start>=m) }.minByOrNull { it.start }?.let { delta to it }
    } ?: return
    val item=next.second
    Panel {
        Title(l("Meu dia","My day"),18)
        Text(l.date(today+next.first)+" · "+time(item.start)+" · "+item.name)
        Hint(l("Prepare água antes dessa atividade.","Set out some water before this activity."))
        Choices(l.list("Adiar 15 min|Dispensar hoje","Delay 15 min|Skip today")) { n-> save { state->
            state.copy(routines=state.routines.map { if(it.id!=item.id) it else if(n==0) it.copy(start=(it.start+15)%1440) else it.copy(except=it.except+today) })
        } }
    }
}
@Composable fun Ui.Routines() {
    var item by remember { mutableStateOf(Routine("",480,540,(1..7).toSet())) }
    Page(l.routine) {
        NextRoutine()
        j.routines.forEach { r->
            Link(r.name+" · "+time(r.start)+" – "+time(r.end),Icons.Rounded.Edit) {item=r}
        }
        Field(l("Atividade","Activity"),item.name) {item=item.copy(name=it)}
        val options=l.list("Acordar|Dormir|Refeição|Café|Estudo|Trabalho|Academia|Transporte|Pausa|Jogos|Encontro","Wake up|Sleep|Meal|Coffee|Study|Work|Gym|Commute|Break|Games|Meetup")
        Choices(options) { i->item=item.copy(name=options[i]) }
        FlowRow {
            for(d in 1..7) FilterChip(d in item.weekdays,{item=item.copy(weekdays=if(d in item.weekdays) item.weekdays-d else item.weekdays+d)},
                {Text(DayOfWeek.of(d).getDisplayName(java.time.format.TextStyle.SHORT,l.locale))},Modifier.padding(2.dp))
        }
        TimeField(l("Início","Start"),item.start) { item=item.copy(start=it) }
        TimeField(l("Fim","End"),item.end) { item=item.copy(end=it) }
        Field(l.trigger,item.trigger) { item=item.copy(trigger=it) }
        Toggle(l.alert,item.reminder) {item=item.copy(reminder=it)}
        Action(l.save,true,enabled=item.name.isNotBlank() && item.weekdays.isNotEmpty()) {
            save { it.copy(routines=it.routines.filterNot { r->r.id==item.id }+item) }
            if(item.reminder) go("alerts") else back()
        }
        if(j.routines.any { it.id==item.id }) Action(l("Excluir","Delete")) {
            save { it.copy(routines=it.routines.filterNot { r->r.id==item.id }) }; back()
        }
    }
}
