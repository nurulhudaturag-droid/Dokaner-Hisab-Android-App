package com.dokanerhisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.dokanerhisab.app.data.CacheIO
import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.LiveRefresh
import com.dokanerhisab.app.data.api.ProductDto
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.domain.Operator
import com.dokanerhisab.app.ui.LocalApp
import com.dokanerhisab.app.ui.RootViewModel
import com.dokanerhisab.app.ui.components.ErrorState
import com.dokanerhisab.app.ui.components.LoadingButton
import com.dokanerhisab.app.ui.components.MoneyInput
import com.dokanerhisab.app.ui.components.ProductImageField
import com.dokanerhisab.app.ui.components.SecretAmount
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun ProductsScreen(nav: NavHostController, rootVm: RootViewModel) {
    val container = LocalApp.current
    val scope = rememberCoroutineScope()
    val bnDigits by container.prefs.bnDigits.collectAsState()
    val privacy by container.prefs.privacy.collectAsState()
    val refreshTick by LiveRefresh.tick.collectAsState()

    var kind by rememberSaveable { mutableStateOf("normal") }
    var q by rememberSaveable { mutableStateOf("") }
    var lowStock by rememberSaveable { mutableStateOf(false) }
    var includeInactive by rememberSaveable { mutableStateOf(false) }
    var items by remember { mutableStateOf(DataCache.get<List<ProductDto>>("products:normal:false:false:") ?: emptyList()) }
    var loading by remember { mutableStateOf(items.isEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    var editing by remember { mutableStateOf<ProductDto?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    // form fields
    var fName by remember { mutableStateOf("") }
    var fCategory by remember { mutableStateOf("") }
    var fSell by remember { mutableStateOf<Long?>(null) }
    var fMin by remember { mutableStateOf("1") }
    var fImage by remember { mutableStateOf<String?>(null) }
    var fActive by remember { mutableStateOf(true) }
    var fOperator by remember { mutableStateOf("grameenphone") }
    var fDenom by remember { mutableStateOf<Long?>(null) }
    var fKind by remember { mutableStateOf("normal") }

    fun load() {
        if (items.isEmpty()) loading = true
        error = null
        val key = "products:" + kind + ":" + lowStock + ":" + includeInactive + ":" + q.trim()
        scope.launch {
            when (val r = CacheIO.load(container.cache, container.api.json, key) {
                container.dokaner.products(q.ifBlank { null }, lowStock, includeInactive, kind, false)
            }) {
                is CacheIO.LoadResult.Value -> { items = r.data; loading = false }
                is CacheIO.LoadResult.Error -> { error = r.message; loading = false }
            }
        }
    }

    LaunchedEffect(kind, q, lowStock, includeInactive, refreshTick) {
        delay(250)
        load()
    }

    fun openForm(p: ProductDto?) {
        editing = p
        formError = null
        if (p == null) {
            fName = ""; fCategory = ""; fSell = null; fMin = "1"; fImage = null; fActive = true
            fOperator = "grameenphone"; fDenom = null; fKind = kind
        } else {
            fName = p.name; fCategory = p.category ?: ""; fSell = p.sell_price; fMin = p.min_stock.toString()
            fImage = p.image_data_url; fActive = p.active == 1; fOperator = p.operator ?: "grameenphone"
            fDenom = p.denomination; fKind = p.kind
        }
        showForm = true
    }

    fun save() {
        busy = true; formError = null
        scope.launch {
            val body = buildJsonObject {
                put("name", fName)
                if (fCategory.isNotBlank()) put("category", fCategory)
                put("sell_price", fSell ?: 0)
                put("min_stock", fMin.toIntOrNull() ?: 1)
                put("active", fActive)
                put("kind", fKind)
                if (fKind == "minute_card") {
                    put("operator", fOperator)
                    put("denomination", fDenom ?: 0)
                }
                if (fImage != null) put("image_data_url", fImage)
            }.toString()
            runCatching {
                if (editing == null) container.dokaner.product(body) else container.dokaner.updateProduct(editing!!.id, body)
            }.onSuccess {
                busy = false; showForm = false
                DataCache.invalidate("products")
                load()
            }.onFailure {
                busy = false; formError = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("পণ্য তালিকা", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { openForm(null) }) { Text("+ নতুন") }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = kind == "normal", onClick = { kind = "normal" }, label = { Text("সাধারণ") })
                    FilterChip(selected = kind == "minute_card", onClick = { kind = "minute_card" }, label = { Text("মিনিট কার্ড") })
                }
            }
            item {
                OutlinedTextField(value = q, onValueChange = { q = it }, modifier = Modifier.fillMaxWidth(), label = { Text("খুঁজুন") }, singleLine = true)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = lowStock, onClick = { lowStock = !lowStock }, label = { Text("লো স্টক") })
                    FilterChip(selected = includeInactive, onClick = { includeInactive = !includeInactive }, label = { Text("নিষ্ক্রিয় সহ") })
                }
            }

            if (loading) item { CircularProgressIndicator() }
            else if (error != null && items.isEmpty()) item { ErrorState(error ?: "ব্যর্থ", onRetry = { load() }) }
            else {
                items(items, key = { it.id }) { p ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name + (if (p.stock_qty <= 0) "  (স্টক শেষ)" else ""), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "স্টক: ${p.stock_qty} | দাম: " + Money.format(p.sell_price, bnDigits = bnDigits),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            SecretAmount(p.stock_value, privacy, bnDigits)
                            TextButton(onClick = { openForm(p) }) { Text("এডিট") }
                            TextButton(onClick = {
                                scope.launch {
                                    runCatching { container.dokaner.deleteProduct(p.id) }
                                        .onSuccess {
                                            DataCache.invalidate("products")
                                            load()
                                        }
                                        .onFailure { error = (it as? com.dokanerhisab.app.data.api.ApiException)?.message ?: it.message }
                                }
                            }) { Text("মুছুন", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "নতুন পণ্য" else "পণ্য এডিট") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = fKind == "normal", onClick = { fKind = "normal" }, label = { Text("সাধারণ") })
                        FilterChip(selected = fKind == "minute_card", onClick = { fKind = "minute_card"; if (fCategory.isBlank()) fCategory = "মিনিট কার্ড" }, label = { Text("মিনিট কার্ড") })
                    }
                    if (fKind == "minute_card") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Operator.entries.forEach { op ->
                                FilterChip(selected = fOperator == op.key, onClick = { fOperator = op.key }, label = { Text(op.labelBn) })
                            }
                        }
                        MoneyInput(fDenom, { fDenom = it }, Modifier.fillMaxWidth(), "কার্ড মূল্য (৳)")
                    }
                    OutlinedTextField(value = fName, onValueChange = { fName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("নাম") }, singleLine = true)
                    OutlinedTextField(value = fCategory, onValueChange = { fCategory = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ক্যাটাগরি") }, singleLine = true)
                    MoneyInput(fSell, { fSell = it }, Modifier.fillMaxWidth(), "বিক্রয় দাম")
                    OutlinedTextField(value = fMin, onValueChange = { fMin = it }, modifier = Modifier.fillMaxWidth(), label = { Text("লো স্টক সতর্কতা") }, singleLine = true)
                    ProductImageField(fImage, { fImage = it })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = fActive, onCheckedChange = { fActive = it })
                        Text("সক্রিয়")
                    }
                    formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { LoadingButton(text = "সংরক্ষণ", loading = busy, onClick = { if (fName.isBlank()) formError = "নাম দিন" else save() }) },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("বাতিল") } }
        )
    }
}