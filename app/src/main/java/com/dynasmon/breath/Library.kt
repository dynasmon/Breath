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

@Composable fun Ui.Library() {
    val topics=l.list("Dependência|Abstinência|Gesto mão-boca|Gatilhos|Sono|Atividade física|Estresse|Rotina|Retomada|Reposição|Ajuda profissional",
        "Dependence|Withdrawal|Hand-to-mouth habit|Triggers|Sleep|Physical activity|Stress|Routine|Starting again|Nicotine replacement|Professional support")
    val texts=l.list(
        "A nicotina pode criar dependência. Além dela, lugares e gestos repetidos podem lembrar o vape. Observe em que momento surge a vontade. Separar a sensação física do hábito ajuda a escolher o que experimentar agora.|Ao parar de usar nicotina, algumas pessoas sentem irritação ou dificuldade de concentração. A experiência varia. Se isso estiver atrapalhando sua rotina, procure um profissional de saúde. Não há um cronograma único para o vape.|Se sente falta de levar a mão à boca, tente um copo com canudo. Se a falta está nas mãos, segure algo pequeno ou desenhe. Observe qual parte do gesto importa para você.|Que situação veio logo antes da vontade? Registre o contexto em poucas palavras. Depois de alguns dias, compare momentos parecidos. Uma associação não prova que uma situação causou a vontade.|Perceba se o sono muda quando você altera seus hábitos. Se fizer sentido, reserve alguns minutos para desacelerar antes de deitar. Se o problema continuar, converse com um profissional.|Se puder, experimente uma caminhada curta em um lugar confortável. Uma volta no quarteirão ou alguns passos em casa podem mudar o foco. Pare se sentir desconforto.|Uma pausa pode ser pequena. Sinta os pés apoiados, deixe os ombros relaxarem e olhe ao redor. Respire de um jeito confortável, sem prender o ar. Se preferir, converse com alguém.|Escolha uma transição que se repete, como o fim do almoço. Deixe pronta uma alternativa simples, como levantar para buscar água. Mais tarde, anote como foi.|Se houve uso, o que já aprendeu continua valendo. Registre se quiser. Pense no que teria sido útil naquele momento e escolha um próximo passo possível.|Gomas e adesivos de nicotina são diferentes do vape. Registre a reposição separadamente. A evidência específica para parar de usar vape ainda é limitada. Tire dúvidas sobre o tratamento com um profissional de saúde.|No Brasil, uma Unidade Básica de Saúde pode orientar sobre o cuidado disponível pelo SUS. Conte o que usa, o que já tentou e o que mais preocupa você. Sintomas graves exigem atendimento urgente local.",
        "Nicotine can cause dependence. Repeated actions and familiar places can also remind you of vaping. Notice when the urge appears. Separating the physical feeling from a familiar habit can help you choose what to try next.|Some people feel irritable or have trouble concentrating when they stop using nicotine. Experiences vary. If symptoms are getting in your way, talk with a health professional. There is no single timeline for quitting vaping.|If you miss bringing your hand to your mouth, try sipping water through a straw. If your hands feel idle, hold a small object or draw. Notice which part of the gesture you miss.|What happened just before the craving? Write down a few words about the setting. After a few days compare similar moments. An association alone cannot establish a cause.|Notice if your sleep changes as your habits change. If it suits you, give yourself a few minutes to wind down before bed. If problems continue, talk to a health professional.|If you can, take a short walk somewhere comfortable. A lap around the block or a few steps indoors may shift your attention. Stop if you feel uncomfortable.|A pause can be short. Feel the ground under your feet, relax your shoulders and look around. Breathe comfortably without holding your breath. You can also talk to someone.|Pick a recurring transition, such as finishing lunch. Have a simple alternative ready, like getting up for a glass of water. Later, jot down how it felt.|If you vaped, you still have what you learned. Log it if you want. Think of what would have helped in that moment and choose a manageable next step.|Nicotine gum and patches are different from vaping. Log replacement separately. Evidence specific to quitting vaping is still limited. Discuss treatment questions with a health professional.|A primary care provider can help you find local support. Share what you use, what you have tried and what concerns you most. For severe symptoms seek urgent local care.")
    var index by rememberSaveable { mutableIntStateOf(-1) }
    Page(l.library) {
        topics.forEachIndexed { i,s->
            Link(s,Icons.Rounded.MenuBook) { index=if(index==i) -1 else i }
            if(i==index) Panel {
                Text(texts[i])
                Hint(l("Experimente anotar","Try writing down"))
                Text(l("O que você percebeu hoje? Escolha uma ação pequena que caiba no seu dia. Depois, registre se foi útil e o que gostaria de fazer diferente.","What did you notice today? Pick one small action that fits into your day. Later, note whether it helped and what you would change."))
                Action(l.types[3]) { go("edit/$today/NOTE/new") }
                Hint(l("Revisado em 16/12/2026","Reviewed Dec 16, 2026"))
                Hint(when(i) {
                    0,1,4->"CDC · cdc.gov/tobacco/e-cigarettes/quitting.html"
                    9->"Cochrane · CD016058"
                    10->"INCA · gov.br/inca · Tratamento do tabagismo"
                    else->"Smokefree · smokefree.gov/quit-vaping-resources/dealing-with-vape-cravings"
                })
            }
        }
    }
}
