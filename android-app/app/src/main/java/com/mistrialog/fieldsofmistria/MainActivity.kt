package com.mistrialog.fieldsofmistria

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mistrialog.fieldsofmistria.ui.navigation.MistriaAppShell
import com.mistrialog.fieldsofmistria.ui.theme.MistriaLogTheme
import com.mistrialog.fieldsofmistria.ui.theme.ThemeMode
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MistriaViewModel by viewModels {
        MistriaViewModel.factory((application as MistriaApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            // Keep status & gesture nav bars 100% transparent edge-to-edge with crisp icon contrast
            LaunchedEffect(useDarkBars) {
                val barStyle = if (useDarkBars) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            MistriaLogTheme(themeMode = uiState.themeMode) {
                MistriaAppShell(
                    uiState = uiState,
                    viewModel = viewModel,
                )
            }
        }
    }
}
