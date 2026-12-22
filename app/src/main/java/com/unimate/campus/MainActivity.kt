package com.unimate.campus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unimate.campus.data.prefs.AppPreferencesState
import com.unimate.campus.ui.UniMateViewModelFactory
import com.unimate.campus.ui.navigation.MainScreen
import com.unimate.campus.ui.theme.UniMateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as UniMateApp
        val factory = UniMateViewModelFactory(app, app.container)

        setContent {
            val prefs by app.container.userPreferences.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = AppPreferencesState()
            )
            UniMateTheme(
                themeMode = prefs.themeMode,
                colorSeed = prefs.colorSeed
            ) {
                MainScreen(
                    container = app.container,
                    factory = factory
                )
            }
        }
    }
}
