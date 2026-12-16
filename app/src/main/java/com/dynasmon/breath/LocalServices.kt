package com.dynasmon.breath

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.datastore.preferences.core.*
import androidx.glance.*
import androidx.glance.action.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.*
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.work.*
import java.time.*
import java.util.concurrent.TimeUnit

private val caption=stringPreferencesKey("caption")
private val language=stringPreferencesKey("language")
private fun target(context:Context,page:String)=Intent(context,MainActivity::class.java).putExtra("page",page)

class GardenReceiver:GlanceAppWidgetReceiver() {
    override val glanceAppWidget=GardenWidget()
}
class GardenWidget:GlanceAppWidget() {
    override val sizeMode=SizeMode.Exact
    override suspend fun provideGlance(context:Context,id:GlanceId) {
        provideContent {
            val prefs=currentState<Preferences>()
            val l=Lang(prefs[language].orEmpty())
            Column(GlanceModifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xffdcefe3)).padding(10.dp)) {
                Text(prefs[caption] ?: "Breath",GlanceModifier.clickable(actionStartActivity(target(context,"home"))))
                Text(l.tabs[2],GlanceModifier.padding(6.dp).clickable(actionStartActivity(target(context,"pause"))))
                if(LocalSize.current.height>=105.dp) Text(l.tabs[1],GlanceModifier.padding(6.dp).clickable(actionStartActivity(target(context,"calendar"))))
                if(LocalSize.current.height>=155.dp) Text(l.tabs[3],GlanceModifier.padding(6.dp).clickable(actionStartActivity(target(context,"progress"))))
            }
        }
    }
}
suspend fun refresh(app:BreathApp,j:Journey) {
    val work=WorkManager.getInstance(app)
    if("notify" in j.flags) work.enqueueUniquePeriodicWork("breath",ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<ReminderWorker>(15,TimeUnit.MINUTES).build())
    else work.cancelUniqueWork("breath")
    val widget=GardenWidget()
    for(id in GlanceAppWidgetManager(app).getGlanceIds(GardenWidget::class.java)) {
        updateAppWidgetState(app,id) {
            it[language]=j.lang
            it[caption]=if("public" in j.flags && "lock" !in j.flags)
                j.names[j.pets.first()]+" · "+Lang(j.lang).days(History(j,LocalDate.now().toEpochDay()).free.size) else "Breath"
        }
        widget.update(app,id)
    }
}
private val Lang.channels get()=list("Pausa|Registro diário|Rotina|Conquistas|Resumo semanal|Tratamento","Pause|Daily check-in|Routine|Achievements|Weekly review|Treatment")
private fun notifyLocal(ctx:Context,j:Journey,i:Int) {
    val nm=ctx.getSystemService(NotificationManager::class.java)
    val l=Lang(j.lang)
    l.channels.forEachIndexed { n,s-> nm.createNotificationChannel(NotificationChannel("breath$n",s,NotificationManager.IMPORTANCE_DEFAULT)) }
    if(!nm.areNotificationsEnabled()) return
    val page=listOf("pause","calendar","home","progress","progress","profile")[i]
    val action=PendingIntent.getActivity(ctx,i,target(ctx,page),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    nm.notify(80+i,NotificationCompat.Builder(ctx,"breath$i").setContentTitle("Breath")
        .setContentText(l("Um momento para você.","A moment for you.")).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setSmallIcon(R.drawable.sprout).setContentIntent(action).setAutoCancel(true).build())
}
class ReminderWorker(ctx:Context,p:WorkerParameters):CoroutineWorker(ctx,p) {
    override suspend fun doWork():Result {
        val app=applicationContext as BreathApp
        val j=app.read() ?: return Result.success()
        val now=ZonedDateTime.now()
        if("notify" !in j.flags || inQuietHours(now.hour,j.info["quiet"]?.toInt() ?: 22,j.info["wake"]?.toInt() ?: 7)) return Result.success()
        val minute=now.hour*60+now.minute
        val day=now.toLocalDate().toEpochDay()
        val p=app.getSharedPreferences("delivery",0)
        var daily=if(p.getLong("date",-1)==day) p.getInt("total",0) else 0
        for(i in 0..5) {
            if("ch$i" !in j.flags) continue
            val times=if(i==2) j.routines.filter { it.reminder && it.occurs(day) }.map { it.start }
                else listOf(j.info["at$i"]?.toInt() ?: 1080)
            val at=times.firstOrNull { minute-it in 0..29 } ?: continue
            if(i==4 && now.dayOfWeek!=DayOfWeek.SUNDAY) continue
            if(i==3 && j.memories.none { it.day==day }) continue
            if(i==0 && History(j,day).uses(day).isNotEmpty()) continue
            val explicit=i==5 || i==2
            if(p.getLong("$i-$at",-1)==day) continue
            if(!explicit && (daily>=3 || System.currentTimeMillis()-p.getLong("last",0)<3600000)) continue
            notifyLocal(app,j,i)
            p.edit().putLong("$i-$at",day).apply { if(!explicit) { daily++; putLong("date",day); putInt("total",daily); putLong("last",System.currentTimeMillis()) } }.apply()
        }
        return Result.success()
    }
}
@Composable fun Ui.Alerts() {
    val ctx=LocalContext.current
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok-> save { it.flag("notify",ok) } }
    Page(l.alert) {
        Hint(l("O Android precisa de permissão para mostrar lembretes locais. Eles podem atrasar por economia de bateria.","Android needs permission for local reminders. Battery settings may delay them."))
        Toggle(l("Permitir notificações","Allow notifications"),"notify" in j.flags) { v->
            if(v && Build.VERSION.SDK_INT>=33) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            else save { it.flag("notify",v) }
        }
        if("notify" in j.flags) {
            Action(l("Enviar teste","Send test")) { notifyLocal(ctx,j,0) }
            TimeField(l("Silêncio a partir de","Quiet from"),(j.info["quiet"]?.toInt() ?: 22)*60) { m->save { it.set("quiet",(m/60).toString()) } }
            TimeField(l("Até","Until"),(j.info["wake"]?.toInt() ?: 7)*60) { m->save { it.set("wake",(m/60).toString()) } }
            l.channels.forEachIndexed { i,s->
                Flag(s,"ch$i")
                if("ch$i" in j.flags && i!=2) TimeField(s,j.info["at$i"]?.toInt() ?: 1080) { m->save { it.set("at$i",m.toString()) } }
            }
        }
    }
}
