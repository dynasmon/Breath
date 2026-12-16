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

import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import androidx.navigation.NavHostController
import androidx.biometric.BiometricPrompt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle

class MainActivity : FragmentActivity() {
    private val vm by viewModels<Model>()
    private var unlocked by mutableStateOf(false)
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) unlocked = false
    }
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val j by vm.data.collectAsStateWithLifecycle()
            val err by vm.error.collectAsStateWithLifecycle()
            val now by vm.now.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) { vm.tick(); delay(15000) }
                }
            }
            val state = j
            val l = Lang(state?.lang.orEmpty())
            val dark = when(state?.theme) { 1->false; 2->true; else->isSystemInDarkTheme() }
            SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).isAppearanceLightStatusBars = !dark
            }
            Skin(dark) {
                Surface(Modifier.fillMaxSize()) {
                    when {
                        state == null -> Box(contentAlignment=Alignment.Center) {
                            if (err) Text(l("Não foi possível abrir os dados.","Unable to open data.")) else CircularProgressIndicator()
                        }
                        "lock" in state.flags && !unlocked -> Box(contentAlignment=Alignment.Center) {
                            Button(onClick={
                                val prompt = BiometricPrompt(this@MainActivity,object: BiometricPrompt.AuthenticationCallback() {
                                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlocked=true }
                                })
                                prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Breath")
                                    .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL or androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK).build())
                            }) { Text(l("Desbloquear","Unlock")) }
                        }
                        else -> key(state.id) {
                            val nav = rememberNavController()
                            val h = remember(state,vm.today) { History(state,vm.today) }
                            val host = remember { SnackbarHostState() }
                            val view = LocalView.current
                            val scope = rememberCoroutineScope()
                            val ui = Ui(state,vm,nav,l,h,now,host) { msg,undo ->
                                if (undo && "buzz" in state.flags) view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                if (undo && "sound" in state.flags) view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                                host.currentSnackbarData?.dismiss()
                                scope.launch {
                                    if (host.showSnackbar(msg,if(undo) l("Desfazer","Undo") else null,duration=SnackbarDuration.Short)==SnackbarResult.ActionPerformed) vm.revert()
                                }
                            }
                            LaunchedEffect(err) { if(err) ui.say(l("Erro ao salvar no aparelho.","Could not save to device."),false) }
                            ui.Shell(intent.getStringExtra("page"))
                        }
                    }
                }
            }
        }
    }
}

class Lang(code: String) {
    val pt = code.ifBlank { Locale.getDefault().language } == "pt"
    val locale = if(pt) Locale.forLanguageTag("pt-BR") else Locale.US
    operator fun invoke(a:String,b:String) = if(pt) a else b
    fun list(a:String,b:String) = invoke(a,b).split('|')
    fun date(day:Long) = day.date().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    fun days(n:Int) = "$n "+if(n==1) invoke("dia","day") else invoke("dias","days")
    val tabs = list("Hoje|Calendário|Apoio|Progresso|Perfil","Today|Calendar|Support|Progress|Profile")
    val moods = list("Tranquilo|Bem|Instável|Difícil","Calm|Okay|Uneasy|Hard")
    val types = list("Sem vape|Uso de vape|Vontade|Diário|Reposição de nicotina|Gasto","Vape-free|Vape use|Craving|Journal|Nicotine replacement|Expense")
    val goals = list("Parar agora|Definir uma data|Reduzir até parar|Já parei|Entender meus hábitos","Quit now|Set a date|Cut down to quit|Already quit|Understand my habits")
    val outcomes = list("Passou|Diminuiu|Igual|Aumentou|Usei vape","Gone|Less intense|Same|Stronger|I vaped")
    val help = invoke("Estou com vontade","I'm having a craving")
    val back = invoke("Voltar","Back")
    val save = invoke("Salvar","Save")
    val routine = invoke("Minha rotina","My routine")
    val map = invoke("Mapa de gatilhos","Trigger map")
    val library = invoke("Biblioteca","Library")
    val trigger = invoke("Gatilho","Trigger")
    val reason = invoke("O que quero cuidar","What matters to me")
    val settings = invoke("Privacidade e dados","Privacy and data")
    val companions = invoke("Companheiros","Companions")
    val alert = invoke("Lembretes","Reminders")
    val used = invoke("Usei vape","I vaped")
    val free = invoke("Continuo sem usar","Still vape-free")
}
val display = FontFamily(Font(R.font.manrope,FontWeight.Bold))
val body = FontFamily(Font(R.font.nunitosans))
val cs @Composable get() = MaterialTheme.colorScheme
val shape = RoundedCornerShape(24.dp)
@Composable fun Skin(dark:Boolean,content:@Composable ()->Unit) {
    val colors = if(dark) darkColorScheme(background=Color(0xff121d1a),surface=Color(0xff1e302a),
        onSurface=Color(0xffeff7ee),primary=Color(0xff9ed8b7),onPrimary=Color(0xff103927),
        primaryContainer=Color(0xff284d40),onPrimaryContainer=Color(0xffcdf4dc),onSurfaceVariant=Color(0xffc1cec6),
        outline=Color(0xff92a99f)) else lightColorScheme(background=Color(0xfff7f8f4),surface=Color.White,
        primary=Color(0xff22654e),onPrimary=Color.White,onSurface=Color(0xff20352d),onBackground=Color(0xff20352d),
        primaryContainer=Color(0xffdcefe3),onPrimaryContainer=Color(0xff194b38),onSurfaceVariant=Color(0xff51665c),outline=Color(0xff789489))
    MaterialTheme(colorScheme=colors,typography=androidx.compose.material3.Typography(bodyLarge=androidx.compose.ui.text.TextStyle(fontFamily=body,fontSize=17.sp,lineHeight=24.sp),
        labelLarge=androidx.compose.ui.text.TextStyle(fontFamily=display,fontWeight=FontWeight.Bold,fontSize=15.sp)),content=content)
}

class Ui(val j:Journey,val vm:Model,val nav:NavHostController,val l:Lang,val h:History,val now:ZonedDateTime,val host:SnackbarHostState,val say:(String,Boolean)->Unit) {
    val today get()=h.today
    fun go(page:String) { nav.navigate(page) { launchSingleTop=true } }
    fun back() { nav.popBackStack() }
    fun save(f:(Journey)->Journey) = vm.update(change=f)
    fun saved() = say(l("Registro salvo","Entry saved"),true)
    fun money(value:Double) = java.text.NumberFormat.getCurrencyInstance(l.locale).apply { currency=java.util.Currency.getInstance(j.currency) }.format(value)
    fun time(t:LocalTime):String {
        val fmt=if(android.text.format.DateFormat.is24HourFormat(vm.app)) "HH:mm" else "h:mm a"
        return t.format(DateTimeFormatter.ofPattern(fmt,l.locale))
    }
    fun time(m:Int)=time(LocalTime.of(m/60,m%60))
    fun used() {
        val e=vm.event(Kind.USE)
        if(j.entries.any { it.kind==Kind.USE && it.instant!=null && e.instant!!-it.instant in 0..1500 }) return
        vm.record(e)
        say(l("Uso registrado. Seu jardim continua aqui.","Use logged. Your garden is still here."),true)
    }
}
@Composable fun Ui.Shell(request:String?) {
    val route by nav.currentBackStackEntryAsState()
    val current=route?.destination?.route
    val roots=listOf("home","calendar","support","progress","profile")
    val index=roots.indexOf(current)
    val icons=listOf(Icons.Rounded.Home,Icons.Rounded.CalendarMonth,Icons.Rounded.FavoriteBorder,Icons.Rounded.BarChart,Icons.Rounded.PersonOutline)
    val initial=if(j.ready) "home" else "welcome"
    LaunchedEffect(Unit) { if(request=="pause" || (j.ready && request in roots)) go(request!!) }
    val pending=j.memories.filter { it.party && it.seen==Seen.PENDING }
    LaunchedEffect(current,pending) {
        if(current=="home" && request!="pause" && pending.isNotEmpty() && "manual" !in j.flags) go("party/auto")
    }
    Scaffold(containerColor=cs.background,contentWindowInsets=WindowInsets.safeDrawing,
        bottomBar={
            if(current !in listOf("pause","chat","play")) Column(Modifier.background(cs.surface).navigationBarsPadding().imePadding(),horizontalAlignment=Alignment.CenterHorizontally) {
                Button(onClick={go("pause")},modifier=Modifier.widthIn(max=620.dp).fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp).heightIn(min=52.dp)) {
                    Icon(Icons.Rounded.Air,null); Spacer(Modifier.width(10.dp)); Text(l.help,fontSize=17.sp)
                }
                if(index>=0) Row(Modifier.fillMaxWidth().heightIn(min=60.dp)) {
                    roots.forEachIndexed { i,r ->
                        val active=i==index
                        Column(Modifier.weight(1f).clip(shape).clickable {
                            if(!active) nav.navigate(r) { popUpTo("home") { saveState=true }; restoreState=true; launchSingleTop=true }
                        }.padding(vertical=4.dp).semantics { selected=active },horizontalAlignment=Alignment.CenterHorizontally) {
                            Box(Modifier.background(if(active) cs.primaryContainer else Color.Transparent,shape).padding(horizontal=12.dp,vertical=3.dp)) {
                                Icon(icons[i],null,tint=if(active) cs.primary else cs.onSurfaceVariant)
                            }
                            Text(l.tabs[i],fontSize=11.sp,lineHeight=14.sp,fontWeight=if(active) FontWeight.Bold else FontWeight.Normal,textAlign=TextAlign.Center)
                        }
                    }
                }
            }
        },snackbarHost={ SnackbarHost(hostState=host) }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).imePadding(),contentAlignment=Alignment.TopCenter) {
            NavHost(nav,initial,Modifier.widthIn(max=680.dp).fillMaxSize()) {
                composable("welcome") { Welcome() }
                composable("home") { Home() }
                composable("pause") { Pause() }
                composable("calendar") { CalendarPage() }
                composable("support") { Support() }
                composable("profile") { Profile() }
                composable("progress") { Progress() }
                composable("garden") { Garden() }
                composable("routine") { Routines() }
                composable("map") { Patterns() }
                composable("library") { Library() }
                composable("chat") { Chat() }
                composable("play") { Play() }
                composable("settings") { Privacy() }
                composable("alerts") { Alerts() }
                composable("pets") { Page(l.companions) { Scene(); Pets(true) } }
                composable("party/{key}") { Party(it.arguments!!.getString("key")!!) }
                composable("edit/{day}/{type}/{id}") {
                    val a=it.arguments!!
                    Edit(a.getString("day")!!.toLong(),Kind.valueOf(a.getString("type")!!),a.getString("id")!!)
                }
            }
        }
    }
}

@Composable fun Ui.Page(title:String="",up:Boolean=true,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(title.isNotEmpty()) Row(verticalAlignment=Alignment.CenterVertically) {
            if(up) IconButton(onClick={back()}) { Icon(Icons.Rounded.ChevronLeft,l.back) }
            Title(title)
        }
        content()
        Spacer(Modifier.height(12.dp))
    }
}
@Composable fun Title(s:String,size:Int=26) = Text(s,fontFamily=display,fontWeight=FontWeight.Bold,fontSize=size.sp,lineHeight=(size+6).sp,modifier=Modifier.semantics { heading() })
@Composable fun Hint(s:String) = Text(s,color=cs.onSurfaceVariant,fontSize=15.sp,lineHeight=21.sp)
@Composable fun Panel(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().background(cs.surface,shape).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Action(s:String,main:Boolean=false,icon:ImageVector?=null,enabled:Boolean=true,click:()->Unit) {
    val mod=Modifier.fillMaxWidth().heightIn(min=50.dp)
    val label:@Composable RowScope.()->Unit={
        if(icon!=null) { Icon(icon,null); Spacer(Modifier.width(8.dp)) }
        Text(s,textAlign=TextAlign.Center)
    }
    if(main) Button(click,mod,enabled,content=label) else FilledTonalButton(click,mod,enabled,contentPadding=PaddingValues(horizontal=8.dp,vertical=10.dp),
        colors=ButtonDefaults.filledTonalButtonColors(containerColor=cs.primaryContainer,contentColor=cs.onPrimaryContainer),content=label)
}
@Composable fun Link(s:String,icon:ImageVector=Icons.Rounded.Spa,click:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(shape).clickable(onClick=click).heightIn(min=52.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=cs.primary); Spacer(Modifier.width(12.dp)); Text(s,Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight,null)
    }
}
@Composable fun Choices(options:List<String>,active:Int=-1,click:(Int)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { i,s ->
            FilterChip(i==active,{click(i)},{Text(s)},shape=CircleShape,modifier=Modifier.heightIn(min=48.dp),
                colors=FilterChipDefaults.filterChipColors(selectedContainerColor=cs.primaryContainer,selectedLabelColor=cs.onPrimaryContainer))
        }
    }
}
@Composable fun Field(label:String,value:String,numeric:Boolean=false,change:(String)->Unit) =
    OutlinedTextField(value,{change(it.take(2000))},Modifier.fillMaxWidth(),label={Text(label)},shape=RoundedCornerShape(16.dp),
        keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text))
@Composable fun Toggle(s:String,on:Boolean,toggle:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(s,Modifier.weight(1f)); Switch(on,toggle,Modifier.semantics { contentDescription=s })
    }
}
@Composable fun Ui.Flag(s:String,k:String) = Toggle(s,k in j.flags) { v->save { it.flag(k,v) } }
@Composable fun Ui.Info(s:String,k:String,num:Boolean=false) = Field(s,j.info[k].orEmpty(),num) { v->save { it.set(k,v) } }
@Composable fun Ui.DateField(label:String,d:Long,min:Long=0,max:Long=today,choose:(Long)->Unit) {
    val ctx=LocalContext.current
    Link("$label · ${l.date(d)}",Icons.Rounded.DateRange) {
        val date=d.date()
        android.app.DatePickerDialog(ctx,{_,y,m,a->choose(LocalDate.of(y,m+1,a).toEpochDay())},date.year,date.monthValue-1,date.dayOfMonth).apply {
            datePicker.minDate=min.date().atStartOfDay(now.zone).toInstant().toEpochMilli()
            datePicker.maxDate=max.date().atTime(23,59).atZone(now.zone).toInstant().toEpochMilli()
        }.show()
    }
}
