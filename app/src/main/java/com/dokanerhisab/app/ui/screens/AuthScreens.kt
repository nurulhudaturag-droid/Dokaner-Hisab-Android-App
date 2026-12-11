package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.dokanerhisab.app.data.api.ApiException
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.components.LoadingButton
import kotlinx.coroutines.launch

/** First-run / server-change screen: paste the server link, tap connect. */
@Composable
fun ConnectScreen(onConnected: () -> Unit) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("দোকানের হিসাব", style = MaterialTheme.typography.headlineMedium)
            Text(
                "আপনার সার্ভারের ঠিকানা (লিংক) দিন",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("সার্ভার লিংক") },
                placeholder = { Text("https://example.pages.dev") },
                singleLine = true,
                enabled = !busy
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            LoadingButton(
                text = "কানেক্ট করুন",
                loading = busy,
                onClick = {
                    val raw = url.trim()
                    if (raw.isEmpty()) { error = "লিংক দিন"; return@LoadingButton }
                    var normalized = raw
                    if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
                        normalized = "https://$normalized"
                    }
                    normalized = normalized.trimEnd('/')
                    busy = true
                    scope.launch {
                        val ok = container.api.ping(normalized)
                        busy = false
                        if (ok) {
                            container.prefs.setBaseUrl(normalized)
                            container.prefs.clearAuth()
                            onConnected()
                        } else {
                            error = "সার্ভারে পৌঁছানো যাচ্ছে না। লিংক ঠিক আছে কিনা দেখুন।"
                        }
                    }
                }
            )
        }
    }
}

/** Setup (first run) or login, decided by GET /auth/status hasUser. */
@Composable
fun LoginScreen(onLoggedIn: () -> Unit, onChangeServer: () -> Unit) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    var hasUser by remember { mutableStateOf<Boolean?>(null) }
    var username by remember { mutableStateOf(container.prefs.username.value.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("আমার দোকান") }
    var setupKey by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { container.dokaner.authStatus() }
            .onSuccess { hasUser = it.hasUser }
            .onFailure { hasUser = false; error = it.message }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (hasUser == false) "নতুন সেটআপ" else "লগইন",
                style = MaterialTheme.typography.headlineSmall
            )
            if (hasUser == null) {
                Text("লোড হচ্ছে…")
            } else if (hasUser == true) {
                OutlinedTextField(value = username, onValueChange = { username = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ইউজারনেম") }, singleLine = true)
                OutlinedTextField(
                    value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("পাসওয়ার্ড") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                LoadingButton(
                    text = "লগইন", loading = busy,
                    onClick = {
                        busy = true; error = null
                        scope.launch {
                            runCatching { container.dokaner.login(username, password) }
                                .onSuccess {
                                    container.prefs.setUsername(username)
                                    busy = false
                                    onLoggedIn()
                                }
                                .onFailure {
                                    busy = false
                                    error = (it as? ApiException)?.message ?: it.message ?: "লগইন ব্যর্থ"
                                }
                        }
                    }
                )
            } else {
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("দোকানের নাম") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ইউজারনেম") }, singleLine = true)
                OutlinedTextField(
                    value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                OutlinedTextField(
                    value = setupKey, onValueChange = { setupKey = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("সেটআপ কী (যদি থাকে)") }, singleLine = true
                )
                LoadingButton(
                    text = "সেটআপ সম্পন্ন করুন", loading = busy,
                    onClick = {
                        busy = true; error = null
                        scope.launch {
                            runCatching { container.dokaner.setup(username, password, shopName, setupKey.ifBlank { null }) }
                                .onSuccess {
                                    container.prefs.setUsername(username)
                                    busy = false
                                    onLoggedIn()
                                }
                                .onFailure {
                                    busy = false
                                    error = (it as? ApiException)?.message ?: it.message ?: "সেটআপ ব্যর্থ"
                                }
                        }
                    }
                )
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = onChangeServer) { Text("সার্ভার বদলান") }
        }
    }
}