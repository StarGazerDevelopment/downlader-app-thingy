package com.stargazer.silo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.stargazer.silo.ui.SiloRoot
import com.stargazer.silo.ui.theme.SiloTheme

class MainActivity : ComponentActivity() {

    private var sharedText: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        sharedText = extractSharedText(intent)
        setContent {
            SiloTheme {
                SiloRoot(initialUrl = sharedText)
            }
        }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
        val url = Regex("https?://\\S+").find(text)?.value
        return url ?: text.takeIf { it.startsWith("http") }
    }
}
