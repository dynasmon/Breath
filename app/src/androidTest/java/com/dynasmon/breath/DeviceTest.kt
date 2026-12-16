package com.dynasmon.breath
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.*

class DeviceTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun encryptedRoundTrip() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(rule.activity,Vault::class.java).build()
        try {
            val j=Journey(start=0,name="test")
            db.dao().save(Snapshot(payload=Codec.seal(j,Codec.key())))
            Assert.assertEquals(j,Codec.open(db.dao().read()!!.payload,Codec.key()))
        } finally { db.close() }
    }
    @Test fun welcomeCheckInAndHelp() {
        rule.waitUntil(120000) { rule.onAllNodesWithText("Português (Brasil)").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Português (Brasil)").performScrollTo().performClick()
        rule.onNodeWithText("Pular").performClick()
        rule.onNodeWithText("Continuo sem usar").performScrollTo().performClick()
        rule.onNodeWithText("Estou com vontade").performClick()
        rule.onNodeWithText("Começar agora").performClick()
        rule.onNodeWithText("Encerrar pausa").performClick()
        rule.onNodeWithText("Passou").performClick()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithText("Hoje").assertExists()
    }
}
