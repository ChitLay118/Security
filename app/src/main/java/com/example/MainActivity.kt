package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.LocaleHelper
import com.example.core.datastore.UserPreferences
import com.example.navigation.NovanexAppShell
import com.example.ui.theme.NovanexCleanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as NovanexApplication

        setContent {
            val prefs by app.container.preferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            val localizedContext = remember(prefs.language) {
                LocaleHelper.localizedContext(this, prefs.language.code)
            }

            key(prefs.language) {
                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides localizedContext.resources.configuration,
                    LocalActivityResultRegistryOwner provides this,
                    LocalOnBackPressedDispatcherOwner provides this
                ) {
                    NovanexCleanTheme(themeMode = prefs.themeMode) {
                        NovanexAppShell(container = app.container)
                    }
                }
            }
        }
    }
}
