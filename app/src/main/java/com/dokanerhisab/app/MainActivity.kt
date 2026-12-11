package com.dokanerhisab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dokanerhisab.app.ui.DokanerRoot
import com.dokanerhisab.app.ui.LocalApp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.theme.DokanerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as DokanerApp).container
        setContent {
            CompositionLocalProvider(LocalApp provides container) {
                val theme by container.prefs.theme.collectAsState()
                val themeColor by container.prefs.themeColor.collectAsState()
                val dark = when (theme) {
                    "dark" -> true
                    "light" -> false
                    else -> isSystemInDarkTheme()
                }
                val view = LocalView.current
                SideEffect {
                    val activity = view.context as? android.app.Activity
                    if (activity != null) {
                        val controller = WindowCompat.getInsetsController(activity.window, view)
                        controller.isAppearanceLightStatusBars = !dark
                        controller.isAppearanceLightNavigationBars = !dark
                    }
                }
                DokanerTheme(darkTheme = dark, themeColor = themeColor) {
                    val rootVm: RootViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = RootViewModel(container) as VM
                    })
                    DokanerRoot(rootVm)
                }
            }
        }
    }
}