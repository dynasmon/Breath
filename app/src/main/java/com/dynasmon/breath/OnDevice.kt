package com.dynasmon.breath

import android.os.Build
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.common.FeatureStatus
import kotlinx.coroutines.withTimeoutOrNull

// Model output is restricted to a topic ID. Only reviewed text is ever displayed.
suspend fun localTopic(message:String?):Int? {
    if(Build.VERSION.SDK_INT<31) return null
    return withTimeoutOrNull(6000) {
        runCatching {
            val client=Generation.getClient()
            try {
                if(client.checkStatus()!=FeatureStatus.AVAILABLE) return@runCatching null
                if(message==null) return@runCatching 7
                val prompt="Classify this Portuguese or English message. Return only one digit. 0 urgent symptoms, 1 medication, 2 hand habit, 3 lapse, 4 stress, 5 sleep, 6 craving, 7 other. Message: "+message.take(600)
                client.generateContent(prompt).candidates.firstOrNull()?.text?.trim()?.toIntOrNull()?.takeIf { it in 0..7 }
            } finally { client.close() }
        }.getOrNull()
    }
}
