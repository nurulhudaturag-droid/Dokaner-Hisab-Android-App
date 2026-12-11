package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.R
import com.dokanerhisab.app.ui.RootViewModel

@Composable
fun MoreScreen(nav: NavHostController, rootVm: RootViewModel, onLogout: () -> Unit, onChangeServer: () -> Unit) {
    val container = LocalApp.current
    val items = listOf(
        "রিপোর্ট" to R.REPORTS,
        "পণ্য তালিকা" to R.PRODUCTS,
        "গ্রাহক" to R.CUSTOMERS,
        "সরবরাহকারী" to R.SUPPLIERS,
        "খরচ" to R.EXPENSES,
        "বিনিয়োগ / সরঞ্জাম" to R.INVESTMENT,
        "ক্যাশ ও ব্যালেন্স" to R.ACCOUNTS,
        "সব এন্ট্রি" to R.ENTRIES,
        "সেটিংস" to R.SETTINGS
    )
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("আরও", style = MaterialTheme.typography.headlineSmall)
            items.forEach { (label, route) ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { nav.navigate(route) }, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(label, modifier = Modifier.weight(1f))
                            Text("›")
                        }
                    }
                }
            }
            TextButton(onClick = onChangeServer, modifier = Modifier.fillMaxWidth()) { Text("সার্ভার বদলান") }
            TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("লগআউট", color = MaterialTheme.colorScheme.error) }
        }
    }
}