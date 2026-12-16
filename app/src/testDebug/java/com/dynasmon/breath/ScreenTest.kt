package com.dynasmon.breath

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.compose.rememberNavController
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()
    @Test fun compact() = capture("360")
    @Config(qualifiers="w640dp-h960dp-mdpi")
    @Test fun tablet() = capture("640")

    private fun capture(size:String) {
        val clock=Clock.fixed(Instant.parse("2026-12-16T14:00:00Z"),ZoneOffset.UTC)
        val now=ZonedDateTime.now(clock)
        val today=now.toLocalDate().toEpochDay()
        val sample=Journey(start=today-190,ready=true,plan=today-9,name="Sam",flags=setOf("manual","still","insights"))
            .confirm(today-31,today-2,today)
            .put(Entry(today-1,Kind.USE,instant=now.minusDays(1).minusHours(2).toInstant().toEpochMilli()))
        val j=(1..4).fold(sample) { s,i->s.put(Entry(today-i,Kind.URGE,instant=now.minusDays(i.toLong()).toInstant().toEpochMilli())) }.evaluate(today)
        lateinit var ui:Ui
        var lang by mutableStateOf("pt")
        var dark by mutableStateOf(false)
        val vm=Model(rule.activity.application,clock)
        rule.setContent {
            Skin(dark) {
                ui=Ui(j,vm,rememberNavController(),Lang(lang),History(j,today),now,remember { SnackbarHostState() }) { _,_-> }
                ui.Shell(null)
            }
        }
        val dir=File("build/screens").apply { mkdirs() }
        rule.waitForIdle()
        rule.onNodeWithText("Estou com vontade").performClick()
        rule.onNodeWithText("Começar agora").assertExists()
        rule.runOnIdle { ui.back() }
        for(language in listOf("pt","en")) for(theme in listOf(false,true)) {
            rule.runOnIdle { lang=language; dark=theme }
            for(page in listOf("home","calendar","support","garden","party/PARTY-30","party/HALF-6","map")) {
                if(page!="home") rule.runOnIdle { ui.go(page) }
                rule.waitForIdle()
                val bitmap=rule.runOnIdle {
                    val root=rule.activity.window.decorView
                    Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888).also { root.draw(android.graphics.Canvas(it)) }
                }
                val file=File(dir,"$size-$language-${if(theme) "dark" else "light"}-${page.substringAfterLast('/')}.png")
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
                if(page!="home") rule.runOnIdle { ui.back() }
            }
        }
    }
}
