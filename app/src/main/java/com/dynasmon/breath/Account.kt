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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.biometric.BiometricManager
import java.io.ByteArrayOutputStream

@Composable fun Ui.Profile() {
    var extra by rememberSaveable { mutableStateOf(false) }
    var costs by rememberSaveable { mutableStateOf(false) }
    Page(l.tabs[4],false) {
        Field(l("Apelido","Nickname"),j.name) { n->save { it.copy(name=n.take(30)) } }
        Panel {
            Link(l.companions,Icons.Rounded.Pets) { go("pets") }
            Link(l.routine,Icons.Rounded.Schedule) { go("routine") }
            Link(l.alert,Icons.Rounded.NotificationsNone) { go("alerts") }
            Link(l.settings,Icons.Rounded.Lock) { go("settings") }
        }
        Title(l("Preferências","Preferences"),20)
        Language()
        Choices(l.list("Automático|Claro|Escuro","Automatic|Light|Dark"),j.theme) { n->save { it.copy(theme=n) } }
        Flag(l("Reduzir movimento","Reduce motion"),"still")
        Flag(l("Som","Sound"),"sound")
        if("sound" in j.flags) Flag(l("Narrar festas com voz offline disponível","Read celebrations with an available offline voice"),"voice")
        Flag(l("Vibração","Vibration"),"buzz")
        Flag(l("Só rever festas no álbum","Only play celebrations in the album"),"manual")
        Info(l.reason,"reason")
        Info(l.trigger,"trigger")
        Info(l("Telefone de apoio","Support phone"),"contact")
        Link(l("Meus hábitos","My habits"),Icons.Rounded.Notes) {extra=!extra}
        if(extra) l.list("Tempo de uso|Frequência|Dispositivo|Concentração informada|Volume|Duração|Reposição de nicotina","Time using|Frequency|Device|Reported strength|Volume|Duration|Nicotine replacement").forEachIndexed { i,s-> Info(s,"habit$i") }
        Link(l("Custos e meta","Costs and goal"),Icons.Rounded.Savings) {costs=!costs}
        if(costs) {
            val codes=listOf("BRL","USD","EUR","GBP")
            Choices(codes,codes.indexOf(j.currency)) { i->save { it.copy(currency=codes[i]) } }
            Hint(l("Some o valor dividido pela duração de cada item, sem repetir despesas. A estimativa usa apenas dias completos confirmados. Trocar a moeda não converte valores.","Each cost divided by its duration is added once. Only confirmed full days contribute to savings. Changing currency does not convert amounts."))
            l.list("Líquidos|Dispositivo|Bobinas|Outros","Liquids|Device|Coils|Other").forEachIndexed { i,s->
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { Info("$s · ${j.currency}","price$i",true) }
                    Box(Modifier.weight(1f)) { Info(l("Dias","Days"),"duration$i",true) }
                }
            }
            Info(l("Minha meta","My goal"),"saving")
            Info(l("Valor","Amount"),"value",true)
            Action(l("Registrar gasto","Log expense")) { go("edit/$today/COST/new") }
        }
        Hint("Breath · 1.0.0")
    }
}

fun csv(j:Journey,l:Lang):ByteArray {
    fun quote(s:String):String {
        val prefix=if(s.trimStart().firstOrNull() in listOf('=','+','-','@')) "'" else ""
        return "\""+prefix+s.replace("\"","\"\"")+"\""
    }
    return buildString {
        appendLine(l("data,tipo,instante,fuso,aproximado,sessoes,gatilho,nota,intensidade,detalhes","date,type,instant,zone,approximate,sessions,trigger,note,intensity,details"))
        j.entries.forEach { e->
            appendLine(listOf(e.day.date(),l.types[e.kind.ordinal],e.instant?.let(Instant::ofEpochMilli),e.zone,e.approximate,
                if(e.kind==Kind.USE) e.sessions else null,e.trigger,e.note,e.intensity,e.details).joinToString(",") { quote(it?.toString().orEmpty()) })
        }
    }.toByteArray()
}
@Composable fun Ui.Privacy() {
    val context=LocalContext.current
    val resolver=context.contentResolver
    val scope=rememberCoroutineScope()
    var pass by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    var restore by remember { mutableStateOf<Journey?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun runTask(job:()->Journey?) {
        busy=true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { job() } }
                .onSuccess { result-> restore=result; if(result==null) say(l("Arquivo salvo.","File saved."),false) }
                .onFailure { say(l("Confira o arquivo e a senha.","Check your file and password."),false) }
            pass=""; busy=false
        }
    }
    val backup=rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri->
        if(uri!=null) runTask { val bytes=Codec.backup(j,pass); requireNotNull(resolver.openOutputStream(uri,"wt")).use { it.write(bytes) }; null }
    }
    val export=rememberLauncherForActivityResult(CreateDocument("text/csv")) { uri->
        if(uri!=null) runTask { requireNotNull(resolver.openOutputStream(uri,"wt")).use {it.write(csv(j,l))}; null }
    }
    val open=rememberLauncherForActivityResult(OpenDocument()) { uri->
        if(uri!=null) runTask {
            val bytes=ByteArrayOutputStream()
            requireNotNull(resolver.openInputStream(uri)).use { input->
                val b=ByteArray(8192)
                while(true) { val n=input.read(b); if(n<0) break; require(bytes.size()+n<=16777216); bytes.write(b,0,n) }
            }
            Codec.restore(bytes.toByteArray(),pass,today)
        }
    }
    Page(l.settings) {
        Hint(l("Os registros são criptografados neste aparelho. Sem conta e sem envio de dados.","Entries are encrypted on this device. No account or data uploads."))
        Toggle(l("Bloqueio do aparelho ou biometria","Device lock or biometrics"),"lock" in j.flags) { v->
            if(!v || BiometricManager.from(context).canAuthenticate(androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL or androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK)==BiometricManager.BIOMETRIC_SUCCESS) save { it.flag("lock",v) }
            else say(l("Configure um bloqueio no Android.","Set up a screen lock on Android."),false)
        }
        Flag(l("Mostrar progresso no widget","Show progress on widget"),"public")
        Title(l("Cópia criptografada","Encrypted backup"),20)
        Hint(l("Use pelo menos 10 caracteres e guarde a senha. Sem ela não é possível recuperar o arquivo.","Use at least 10 characters and keep the password safe. Recovery requires it."))
        OutlinedTextField(pass,{pass=it},Modifier.fillMaxWidth(),label={Text(l("Senha","Password"))},visualTransformation=PasswordVisualTransformation())
        if(busy) LinearProgressIndicator()
        Action(l("Criar cópia","Back up"),true,enabled=!busy && pass.length>=10) {backup.launch("Breath.breath")}
        Action(l("Restaurar","Restore"),enabled=!busy && pass.length>=10) {open.launch(arrayOf("*/*"))}
        if(restore!=null) Confirm(l("Substituir todos os dados deste aparelho?","Replace all data on this device?"),{restore=null}) {
            val next=restore!!
            vm.undo=null
            save { next.flag("lock","lock" in j.flags) }; restore=null
        }
        Hint(l("O CSV é legível por qualquer pessoa com acesso a ele.","Anyone with access can read the CSV."))
        Action(l("Exportar CSV","Export CSV"),enabled=!busy) {export.launch("Breath.csv")}
        TextButton({deleting=true}) { Text(l("Excluir todos os dados","Delete all data"),color=cs.error) }
        if(deleting) Confirm(l("Apagar permanentemente a jornada deste aparelho?","Permanently erase this journey from this device?"),{deleting=false}) {
            vm.update(erase=true) { Journey(start=today) }
        }
    }
}
