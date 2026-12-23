package com.ajedrezrpg.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.ajedrezrpg.shared.data.AndroidAppContainer
import com.ajedrezrpg.shared.ui.AjedrezRpgApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContext = applicationContext
        setContent {
            val container = remember { AndroidAppContainer(appContext) }
            AjedrezRpgApp(
                kingdomRepository = container.kingdomRepository,
                preferencesRepository = container.preferencesRepository,
                matchRepository = container.matchRepository,
                campaignRepository = container.campaignRepository,
                progressionRepository = container.progressionRepository,
                clockMs = { System.currentTimeMillis() }
            )
        }
    }
}
