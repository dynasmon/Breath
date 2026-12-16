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

val Lang.status get()=list("Sem dados|Hoje, em andamento|Sem vape|Com uso","No data|Today, in progress|Vape-free|Vaped")
val Lang.strategies get()=list("Respirar|Observar ao redor|Caminhar|Água|Ocupar as mãos|Mudar de ambiente|Conversar|Jogar","Breathing|Notice surroundings|Walking|Water|Busy hands|Change scenery|Talk|Play")

@Composable fun Ui.Day(d:Long,cell:Boolean,select:((Long)->Unit)?=null) {
    val status=h.status(d)
    val urge=h.events(d).any { it.kind==Kind.URGE }
    val color=listOf(Color(0xffe6ebe7),Color(0xff91bce5),Color(0xff82b89a),Color(0xfff5d88a))[status.ordinal]
    val desc=l.date(d)+" · "+l.status[status.ordinal]+if(urge) " · "+l.types[2] else ""
    Column(Modifier.width(if(cell) 42.dp else 34.dp).heightIn(min=48.dp).clip(CircleShape)
        .clickable(enabled=d in j.start..today && select!=null) { select?.invoke(d) }.clearAndSetSemantics {
            contentDescription=desc
            if(select!=null && d in j.start..today) onClick { select(d); true }
        },horizontalAlignment=Alignment.CenterHorizontally) {
        if(!cell) Hint(d.date().dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT,l.locale).take(3))
        Box(Modifier.size(32.dp).background(color,CircleShape),contentAlignment=Alignment.Center) {
            Text(if(cell) d.date().dayOfMonth.toString() else listOf("–","•","✓","+")[status.ordinal],color=Color(0xff20352d),fontSize=15.sp)
        }
        if(urge) Text("•",color=cs.primary,lineHeight=12.sp,fontSize=14.sp)
    }
}
@Composable fun Ui.CalendarPage() {
    var date by rememberSaveable { mutableLongStateOf(today) }
    var week by rememberSaveable { mutableStateOf(false) }
    var from by rememberSaveable { mutableLongStateOf(j.start) }
    var confirm by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    Page(l.tabs[1],false) {
        Choices(l.list("Mês|Semana","Month|Week"),if(week)1 else 0) { week=it==1 }
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton({ date=maxOf(j.start,if(week) date-7 else date.date().minusMonths(1).toEpochDay()) }) { Icon(Icons.Rounded.ChevronLeft,l.back) }
            Box(Modifier.weight(1f),contentAlignment=Alignment.Center) { Title(date.date().format(DateTimeFormatter.ofPattern("MMMM yyyy",l.locale)),19) }
            IconButton({ date=minOf(today,if(week) date+7 else date.date().plusMonths(1).toEpochDay()) }) { Icon(Icons.Rounded.ChevronRight,l("Avançar","Next")) }
        }
        val first=if(week) date.date() else date.date().withDayOfMonth(1)
        val start=first.toEpochDay()-first.dayOfWeek.value%7
        Row { repeat(7) { Text((start+it).date().dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT,l.locale),Modifier.weight(1f),textAlign=TextAlign.Center,fontSize=14.sp) } }
        val rows=if(week) 1 else ((first.dayOfWeek.value%7+first.lengthOfMonth()+6)/7)
        Column {
            repeat(rows) { r-> Row {
                repeat(7) { i->
                    val d=start+7*r+i
                    Box(Modifier.weight(1f).then(if(d==date) Modifier.border(2.dp,cs.primary,shape) else Modifier),contentAlignment=Alignment.Center) {
                        if(week || d.date().month==first.month) Day(d,true) { date=it }
                    }
                }
            } }
        }
        Hint(l("Verde · sem vape   Amarelo · uso   Azul · hoje   Cinza · sem dados   • vontade","Green · vape-free   Yellow · use   Blue · today   Gray · no data   • craving"))
        DateField(l("Registros","Entries"),date,j.start) { date=it }
        if(h.uses(date).isEmpty()) Action(if(date==today) l.free else l("Confirmar sem vape","Confirm vape-free")) {
            vm.record(Entry(date,Kind.FREE)); saved()
        }
        h.events(date).sortedByDescending { it.instant }.forEach { e->
            Link(l.types[e.kind.ordinal]+" · "+(e.localTime()?.let { (if(e.approximate)"≈ " else "")+time(it) } ?: l("Sem hora","Time unknown"))+
                if(e.note.isBlank()) "" else " · "+e.note.take(44),Icons.Rounded.Edit) { go("edit/$date/${e.kind}/${e.id}") }
        }
        Choices(l.types.drop(1).map { "+ $it" }) { go("edit/$date/${Kind.entries[it+1]}/new") }
        HorizontalDivider()
        Title(l("Confirmar intervalo","Confirm a range"),20)
        DateField(l("De","From"),minOf(date,from),j.start,date) { from=it }
        Action(l("Até ","Through ")+l.date(date),enabled=from<=date) { confirm=true }
        if(confirm) Confirm(l("Confirmar dias sem vape? Dias com uso serão preservados.","Confirm vape-free days? Days with use will be kept."),{confirm=false}) {
            vm.update(true) { it.confirm(from,date,today) }; confirm=false; saved()
        }
        Field(l("Buscar no diário","Search journal"),query) {query=it}
        if(query.isNotBlank()) j.entries.filter { it.kind==Kind.NOTE && (it.note+it.details.values.joinToString()).contains(query,true) }.takeLast(50).forEach {
            Link(l.date(it.day)+" · "+it.note.take(42)) { go("edit/${it.day}/NOTE/${it.id}") }
        }
    }
}
@Composable fun Ui.Confirm(s:String,dismiss:()->Unit,yes:()->Unit) {
    AlertDialog(onDismissRequest=dismiss,text={Text(s)},confirmButton={TextButton(yes) {Text(l("Confirmar","Confirm"))}},
        dismissButton={TextButton(dismiss){Text(l.back)}})
}
@Composable fun Ui.TimeField(label:String,minute:Int,choose:(Int)->Unit) {
    val ctx=LocalContext.current
    Link(label+" · "+time(minute),Icons.Rounded.Schedule) {
        android.app.TimePickerDialog(ctx,{_,h,m->choose(h*60+m)},minute/60,minute%60,android.text.format.DateFormat.is24HourFormat(ctx)).show()
    }
}
@Composable fun Ui.Edit(day:Long,kind:Kind,id:String) {
    val old=j.entries.find { it.id==id }
    var e by remember { mutableStateOf(old ?: Entry(day,kind)) }
    var precision by remember { mutableIntStateOf(if(e.instant==null) 2 else if(e.approximate) 1 else 0) }
    var min by remember { mutableIntStateOf((e.localTime() ?: now.toLocalTime()).toSecondOfDay()/60) }
    var remove by remember { mutableStateOf(false) }
    Page(l.types[kind.ordinal]) {
        DateField(l("Data","Date"),e.day,j.start) { e=e.copy(day=it) }
        Choices(l.list("Hora exata|Aproximada|Não lembro","Exact time|Approximate|Unknown"),precision) { precision=it }
        if(precision!=2) TimeField(l("Horário","Time"),min) { min=it }
        if(kind==Kind.USE) {
            Hint(l("Sessões neste registro","Sessions in this entry"))
            Choices(l.list("Não sei|Uma|Mais de uma","Unknown|One|More than one"),e.sessions) { e=e.copy(sessions=it) }
        }
        if(kind==Kind.URGE || kind==Kind.USE || kind==Kind.NOTE) {
            Field(l.trigger,e.trigger) { e=e.copy(trigger=it) }
            Hint(l("Intensidade","Intensity")+" · "+(e.intensity ?: "—"))
            Slider((e.intensity ?: 0).toFloat(),{e=e.copy(intensity=it.toInt())},valueRange=0f..10f,steps=9)
            Choices(l.moods,e.mood ?: -1) { e=e.copy(mood=it) }
        }
        if(kind==Kind.URGE) {
            Choices(l.strategies,e.strategy ?: -1) { e=e.copy(strategy=it) }
            Choices(l.outcomes,e.outcome ?: -1) { e=e.copy(outcome=it) }
        }
        val labels=when(kind) {
            Kind.NOTE->l.list("Ansiedade|Estresse|Sono|Energia|Gratidão|Pequena conquista","Anxiety|Stress|Sleep|Energy|Gratitude|Small win")
            Kind.USE->l.list("Puxadas|Duração|Contexto|Estratégia|Resultado","Puffs|Duration|Context|Strategy|Outcome")
            Kind.COST->listOf(j.currency)
            Kind.NRT->listOf(l("Goma, adesivo ou outro","Gum, patch or other"))
            else->emptyList()
        }
        labels.forEachIndexed { i,s-> Field(s,e.details["$i"].orEmpty(),kind==Kind.COST) { e=e.copy(details=e.details+("$i" to it)) } }
        Field(l("Observações","Notes"),e.note) {e=e.copy(note=it)}
        val at=if(precision==2) null else dateTime(e.day,min,ZoneId.of(e.zone))
        val valid=(precision==2 || (at!=null && at<=System.currentTimeMillis())) && (kind!=Kind.FREE || h.uses(e.day).isEmpty())
        if(!valid) Hint(l("Confira a data, a hora ou registros de uso.","Check the date, time or existing use entries."))
        Action(l.save,true,enabled=valid) {
            vm.record(e.copy(instant=at,approximate=precision==1)); back(); saved()
        }
        if(old!=null) Action(l("Excluir","Delete")) { remove=true }
        if(remove) Confirm(l("Excluir este registro? A exclusão não confirma um dia sem vape.","Delete entry? Deleting does not confirm a vape-free day."),{remove=false}) {
            vm.update(true) { it.copy(entries=it.entries.filterNot { x->x.id==id }) }; back(); saved()
        }
    }
}
