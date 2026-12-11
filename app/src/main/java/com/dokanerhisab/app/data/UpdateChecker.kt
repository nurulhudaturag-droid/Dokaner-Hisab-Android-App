package com.dokanerhisab.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

@Serializable
data class UpdateInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val notes: String = "",
    val publishedAt: String = ""
)

/**
 * Checks the GitHub "latest" release for a newer APK and installs it in-place.
 * Reads update.json published by .github/workflows/release.yml.
 */
object UpdateChecker {
    private const val UPDATE_JSON_URL =
        "https://github.com/nurulhudaturag-droid/Dokaner-Hisab-Android-App/releases/latest/download/update.json"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /** Returns the latest UpdateInfo, or null when offline/unparseable. */
    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(UPDATE_JSON_URL).build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@runCatching null
                val root = json.parseToJsonElement(res.body?.string() ?: "") as? JsonObject ?: return@runCatching null
                UpdateInfo(
                    versionCode = (root["versionCode"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0,
                    versionName = (root["versionName"] as? JsonPrimitive)?.content ?: "",
                    apkUrl = (root["apkUrl"] as? JsonPrimitive)?.content ?: "",
                    sha256 = (root["sha256"] as? JsonPrimitive)?.content ?: "",
                    notes = (root["notes"] as? JsonPrimitive)?.content ?: "",
                    publishedAt = (root["publishedAt"] as? JsonPrimitive)?.content ?: ""
                )
            }
        }.getOrNull()
    }

    /** Downloads the APK into cache/updates/ and returns the file, or null on failure. */
    suspend fun downloadApk(context: Context, apkUrl: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val file = File(dir, "update.apk")
            val req = Request.Builder().url(apkUrl).build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@runCatching null
                res.body?.byteStream()?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
            }
            file
        }.getOrNull()
    }

    /** Launches the system package installer for the downloaded APK. */
    fun install(context: Context, apk: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + context.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settings) }
            return
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}