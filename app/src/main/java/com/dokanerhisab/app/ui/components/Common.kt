package com.dokanerhisab.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.dokanerhisab.app.R
import com.dokanerhisab.app.domain.Bangla
import com.dokanerhisab.app.domain.Money
import com.dokanerhisab.app.domain.Wallet
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream

// ---------- money input ----------

@Composable
fun MoneyInput(
    value: Long?,
    onValueChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    resetKey: Any? = Unit,
    placeholder: String = "০"
) {
    var draft by remember { mutableStateOf(value?.let { Money.formatPlain(it) } ?: "") }
    LaunchedEffect(resetKey) { draft = value?.let { Money.formatPlain(it) } ?: "" }
    OutlinedTextField(
        value = draft,
        onValueChange = { new ->
            draft = new
            onValueChange(Money.parseTakaToPaisa(new))
        },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { if (label != null) Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.bodyLarge
    )
}

// ---------- payment split ----------

data class PaymentValue(
    val cash: Long = 0,
    val digital: Long = 0,
    val bank: Long = 0,
    val home: Long = 0,
    val due: Long = 0,
    val capital: Long = 0,
    val wallet: String? = null
)

enum class SplitMode { Sale, Expense, Plain }

@Composable
fun PaymentSplit(
    total: Long,
    value: PaymentValue,
    mode: SplitMode,
    onChange: (PaymentValue) -> Unit,
    bnDigits: Boolean = false,
    modifier: Modifier = Modifier,
    resetKey: Any? = Unit,
    extended: Boolean = false
) {
    val sum = value.cash + value.digital + value.bank + value.home +
        (if (mode == SplitMode.Sale) value.due else 0L) +
        (if (mode == SplitMode.Expense) value.capital else 0L)
    val diff = sum - total

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MoneyInput(value.cash, { onChange(value.copy(cash = it ?: 0)) }, Modifier.weight(1f), "ক্যাশ", resetKey = resetKey)
            MoneyInput(value.digital, { v ->
                val d = v ?: 0
                onChange(value.copy(digital = d, wallet = if (d > 0) value.wallet ?: "bkash" else value.wallet))
            }, Modifier.weight(1f), "ডিজিটাল", resetKey = resetKey)
        }
        if (extended) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoneyInput(value.bank, { onChange(value.copy(bank = it ?: 0)) }, Modifier.weight(1f), "ব্যাংক", resetKey = resetKey)
                MoneyInput(value.home, { onChange(value.copy(home = it ?: 0)) }, Modifier.weight(1f), "বাসা/সিন্দুক", resetKey = resetKey)
            }
        }
        if (mode == SplitMode.Sale) {
            MoneyInput(value.due, { onChange(value.copy(due = it ?: 0)) }, Modifier.fillMaxWidth(), "বাকি", resetKey = resetKey)
        }
        if (mode == SplitMode.Expense) {
            MoneyInput(value.capital, { onChange(value.copy(capital = it ?: 0)) }, Modifier.fillMaxWidth(), "মালিকের পকেট", resetKey = resetKey)
        }
        if (value.digital > 0) {
            Text("ডিজিটাল ওয়ালেট", style = MaterialTheme.typography.labelMedium)
            Wallet.choices(value.wallet).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { w ->
                        FilterChip(
                            selected = value.wallet == w.key,
                            onClick = { onChange(value.copy(wallet = w.key)) },
                            label = { Text(w.labelBn) }
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { onChange(value.copy(cash = total, digital = 0, bank = 0, home = 0, due = 0, capital = 0)) }) { Text("সব ক্যাশ") }
            TextButton(onClick = { onChange(value.copy(cash = 0, digital = total, bank = 0, home = 0, due = 0, capital = 0, wallet = value.wallet ?: "bkash")) }) { Text("সব ডিজিটাল") }
            if (mode == SplitMode.Sale) {
                TextButton(onClick = { onChange(value.copy(cash = 0, digital = 0, bank = 0, home = 0, due = total, capital = 0)) }) { Text("সব বাকি") }
            }
            if (mode == SplitMode.Expense) {
                TextButton(onClick = { onChange(value.copy(cash = 0, digital = 0, bank = 0, home = 0, due = 0, capital = total)) }) { Text("মালিকের পকেট") }
            }
        }
        if (extended) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onChange(value.copy(cash = 0, digital = 0, bank = total, home = 0, due = 0, capital = 0)) }) { Text("সব ব্যাংক") }
                TextButton(onClick = { onChange(value.copy(cash = 0, digital = 0, bank = 0, home = total, due = 0, capital = 0)) }) { Text("সব সিন্দুক") }
            }
        }
        val statusColor = when {
            total == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
            diff == 0L -> MaterialTheme.colorScheme.primary
            diff < 0L -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.error
        }
        val statusText = when {
            total == 0L -> ""
            diff == 0L -> "পেমেন্ট মিলেছে"
            diff < 0L -> "বাকি আছে: " + Money.format(-diff, bnDigits = bnDigits)
            else -> "বেশি হয়েছে: " + Money.format(diff, bnDigits = bnDigits)
        }
        if (statusText.isNotEmpty()) Text(statusText, color = statusColor, style = MaterialTheme.typography.labelLarge)
    }
}

// ---------- combobox ----------

data class ComboItem(val label: String, val meta: String? = null, val payload: Any? = null)

@Composable
fun Combobox(
    items: List<ComboItem>,
    onPick: (ComboItem) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    allowNew: Boolean = false,
    onNew: (String) -> Unit = {},
    placeholder: String = "",
    initialText: String = ""
) {
    var text by remember { mutableStateOf(initialText) }
    var open by remember { mutableStateOf(false) }
    val q = text.trim().lowercase()
    val matches = remember(items, q) {
        if (q.isEmpty()) items.take(30)
        else {
            val starts = items.filter { it.label.lowercase().startsWith(q) }
            val contains = items.filter { !it.label.lowercase().startsWith(q) && it.label.lowercase().contains(q) }
            (starts + contains).take(30)
        }
    }
    val exact = items.any { it.label.equals(text.trim(), ignoreCase = true) }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; open = true },
            modifier = Modifier.fillMaxWidth(),
            label = { if (label != null) Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            trailingIcon = {
                if (text.isNotEmpty()) {
                    TextButton(onClick = { text = ""; open = false }) { Text("মুছুন") }
                }
            }
        )
        if (open && (matches.isNotEmpty() || (allowNew && text.trim().isNotEmpty() && !exact))) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    matches.forEach { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    text = item.label
                                    onPick(item)
                                    open = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(item.label, style = MaterialTheme.typography.bodyMedium)
                            item.meta?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (allowNew && text.trim().isNotEmpty() && !exact) {
                        Text(
                            "+ \"${text.trim()}\" যোগ করুন",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNew(text.trim()); open = false }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

// ---------- secret amount ----------

@Composable
fun SecretAmount(
    paisa: Long,
    privacy: Boolean,
    bnDigits: Boolean = false,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(revealed) {
        if (revealed) { delay(10_000); revealed = false }
    }
    if (!privacy || revealed) {
        Text(Money.format(paisa, bnDigits = bnDigits), modifier = modifier, style = style, color = color)
    } else {
        Text(
            "৳ •••••",
            modifier = modifier.clickable { revealed = true },
            style = style,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color.copy(alpha = 0.7f)
        )
    }
}

// ---------- product image ----------

object ImageTools {
    const val MAX_CHARS = 250_000

    fun decodeDataUrl(value: String?): Bitmap? {
        if (value.isNullOrBlank()) return null
        val comma = value.indexOf(',')
        if (comma < 0) return null
        return runCatching {
            val bytes = Base64.decode(value.substring(comma + 1), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun processToDataUrl(context: Context, uri: android.net.Uri): String? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > 800 || opts.outHeight / sample > 800) sample *= 2
            val bmpOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bmpOpts)
            } ?: return null
            var quality = 80
            var scale = 1f
            var out: String? = null
            for (attempt in 0 until 5) {
                val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                val candidate = "data:image/jpeg;base64,$b64"
                if (candidate.length <= MAX_CHARS) { out = candidate; break }
                quality -= 20
                scale *= 0.75f
                if (quality < 20) break
            }
            out
        }.getOrNull()
    }
}

@Composable
fun ProductImageField(
    value: String?,
    onChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "ছবি (ঐচ্ছিক)"
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onChange(ImageTools.processToDataUrl(context, uri))
    }
    val bitmap = remember(value) { ImageTools.decodeDataUrl(value) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.size(72.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.small
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("ছবি নির্বাচন") }
                if (value != null) {
                    TextButton(onClick = { onChange(null) }) { Text("ছবি সরান") }
                }
            }
        }
    }
}

// ---------- misc ----------

@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.34f))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
fun BrandLogo(size: Dp = 88.dp, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 8.dp
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher_round),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (icon != null) IconTile(icon = icon, tint = accent, size = 34.dp)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(40.dp)
            )
        }
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(message, color = MaterialTheme.colorScheme.error)
        if (onRetry != null) Button(onClick = onRetry) { Text("আবার চেষ্টা করুন") }
    }
}

@Composable
fun LoadingButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth()
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
        }
        Text(text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পেছনে")
                }
            }
        },
        actions = { actions() }
    )
}