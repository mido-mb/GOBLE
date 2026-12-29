package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.domain.model.AppUpdateInfo
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PUBLIC_APK_URL = "https://github.com/mido-mb/goble-downloads/releases/latest/download/GOBLE.apk"

@Composable
fun GobleInAppUpdateScreen(info: AppUpdateInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var downloadedMb by remember { mutableStateOf(0.0) }
    var totalMb by remember { mutableStateOf(0.0) }
    var error by remember { mutableStateOf<String?>(null) }
    var apkFile by remember { mutableStateOf<File?>(null) }
    val downloadUrl = if (info.updateUrl.contains("goble-downloads")) info.updateUrl else PUBLIC_APK_URL
    fun install(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)))
            return
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
    fun startDownload() {
        downloading = true; error = null; progress = 0f; downloadedMb = 0.0; totalMb = 0.0; apkFile = null
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                    val out = File(dir, "GOBLE-update.apk")
                    var connection = URL(downloadUrl).openConnection() as HttpURLConnection
                    connection.instanceFollowRedirects = true
                    connection.connectTimeout = 30000; connection.readTimeout = 30000
                    var redirects = 0
                    while (connection.responseCode in 301..308 && redirects < 5) {
                        val location = connection.getHeaderField("Location") ?: break
                        connection.disconnect()
                        connection = URL(location).openConnection() as HttpURLConnection
                        connection.instanceFollowRedirects = true
                        connection.connectTimeout = 30000; connection.readTimeout = 30000
                        redirects++
                    }
                    if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP " + connection.responseCode)
                    val total = connection.contentLengthLong
                    withContext(Dispatchers.Main) { totalMb = if (total > 0) total / 1048576.0 else 0.0 }
                    connection.inputStream.use { input ->
                        out.outputStream().use { output ->
                            val buffer = ByteArray(8192); var read: Int; var done = 0L
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read); done += read
                                val d = done
                                withContext(Dispatchers.Main) {
                                    downloadedMb = d / 1048576.0
                                    progress = if (total > 0) d.toFloat() / total.toFloat() else 0f
                                }
                            }
                        }
                    }
                    connection.disconnect()
                    if (!out.exists() || out.length() == 0L) throw IllegalStateException("empty file")
                    out
                }
                apkFile = file; downloading = false; progress = 1f
                install(file)
            } catch (e: Exception) {
                downloading = false; error = "فشل تحميل التحديث. تحقق من الاتصال وحاول مرة أخرى."
            }
        }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text(text = "يوجد تحديث جديد", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "الإصدار الحالي: " + info.currentVersionName + "  •  الإصدار الجديد: " + info.latestVersionName, style = MaterialTheme.typography.bodyLarge)
            if (info.releaseNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "ما الجديد", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = info.releaseNotes, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(24.dp))
            if (downloading || progress > 0f) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "جارٍ التحميل داخل التطبيق: " + (progress * 100).toInt() + "%  •  " + String.format("%.1f", downloadedMb) + " / " + String.format("%.1f", totalMb) + " MB", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(16.dp))
            }
            if (error != null) {
                Text(text = error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(16.dp))
            }
            if (apkFile != null && !downloading) {
                Button(onClick = { install(apkFile!!) }, modifier = Modifier.fillMaxWidth()) { Text("تثبيت التحديث") }
            } else {
                Button(onClick = { startDownload() }, enabled = !downloading, modifier = Modifier.fillMaxWidth()) {
                    Text(if (error != null) "إعادة المحاولة" else "تحديث الآن")
                }
            }
            if (!info.isForceUpdate && !downloading) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("لاحقا") }
            }
        }
    }
}
