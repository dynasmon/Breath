package com.dynasmon.breath

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.compose.rememberNavController
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w360dp-h720dp-mdpi")
class FlowTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()

    // Exercise navigation and event state only. Keystore and Room are tested on the AVD.
    @Test fun firstRunToPause() {
        val clock=Clock.fixed(Instant.parse("2026-12-16T14:00:00Z"),ZoneOffset.UTC)
        val vm=Model(rule.activity.application,clock)
        rule.setContent {
            val j by vm.data.collectAsState()
            val nav=rememberNavController()
            val host=remember { SnackbarHostState() }
            val state=j
            if(state!=null) Skin(false) {
                Ui(state,vm,nav,Lang(state.lang),History(state,vm.today),ZonedDateTime.now(clock),host) { _,_-> }.Shell(null)
            }
        }
        rule.waitUntil(20000) { vm.data.value!=null }
        fun press(s:String) { rule.onNodeWithText(s).performScrollTo().performClick() }
        press("Português (Brasil)")
        repeat(3) { press("Continuar") }
        press("Abrir meu jardim")
        press("Continuo sem usar")
        rule.onNodeWithText("Estou com vontade").performClick()
        press("Começar agora")
        press("Encerrar pausa")
        press("Passou")
        rule.onNodeWithText("Hoje").assertExists()
        Assert.assertEquals(listOf(Kind.FREE,Kind.URGE),vm.data.value!!.entries.map { it.kind })
        Assert.assertEquals(0,vm.data.value!!.entries.last().outcome)
        press("Usei vape")
        Assert.assertEquals(Status.USED,History(vm.data.value!!,vm.today).status(vm.today))
        rule.runOnIdle { vm.revert() }
        Assert.assertEquals(0,vm.data.value!!.entries.count { it.kind==Kind.USE })
    }
}
