package com.dokanerhisab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.dokanerhisab.app.ui.DokanerRoot
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.containerViewModel
import com.dokanerhisab.app.ui.theme.DokanerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as DokanerApp).container
        setContent {
            CompositionLocalProvider(LocalApp provides container) {
                val theme by container.prefs.theme.collectAsState()
                val dark = when (theme) {
                    "dark" -> true
                    "light" -> false
                    else -> isSystemInDarkTheme()
                }
                DokanerTheme(darkTheme = dark) {
                    val rootVm: RootViewModel = containerViewModel { RootViewModel(it) }
                    DokanerRoot(rootVm)
                }
            }
        }
    }
}