package com.deutschlock.app.update

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.core.view.WindowCompat
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.ui.theme.LiquidGlassBackdrop
import com.deutschlock.app.ui.theme.DeutschLockTheme
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassBackdrop
import com.deutschlock.app.ui.theme.liquidGlassMaterial
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UpdateActivity : ComponentActivity() {
    private var progress by mutableFloatStateOf(0f)
    private var downloadedBytes by mutableIntStateOf(0)
    private var status by mutableStateOf("Preparing your update…")
    private var error by mutableStateOf<String?>(null)
    private var apkFile: File? = null
    private var permissionRequestPending = false
    private var downloadStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = BlockedAppsStore(this)
        val releaseVersion = intent.getStringExtra(UpdateManager.EXTRA_VERSION).orEmpty()
        val apkUrl = intent.getStringExtra(UpdateManager.EXTRA_APK_URL).orEmpty()
        setContent {
            DeutschLockTheme(
                dark = store.darkTheme,
                liquidGlass = store.liquidGlassTheme,
                amoled = store.liquidGlassAmoled,
                glassFrost = store.liquidGlassFrost,
                glassDistortion = store.liquidGlassDistortion,
            ) {
                SideEffect {
                    val darkBars = if (store.liquidGlassTheme) store.liquidGlassAmoled else store.darkTheme
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !darkBars
                        isAppearanceLightNavigationBars = !darkBars
                    }
                }
                val backdrop = rememberLayerBackdrop()
                androidx.compose.runtime.CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdrop) {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                        if (store.liquidGlassTheme) LiquidGlassBackdrop(
                            Modifier.fillMaxSize(),
                            dark = store.liquidGlassAmoled,
                            backgroundEnabled = store.liquidGlassBackgroundEnabled,
                            backgroundId = store.liquidGlassBackgroundId,
                        )
                        UpdateDownloadScreen(
                            version = releaseVersion,
                            progress = progress,
                            downloadedBytes = downloadedBytes,
                            status = status,
                            error = error,
                            ready = apkFile != null,
                            onInstall = ::startInstaller,
                            onRetry = {
                                error = null
                                if (apkFile != null) startInstaller() else beginDownload(apkUrl)
                            },
                        )
                    }
                }
            }
        }
        if (apkUrl.isBlank()) {
            error = "The update link is missing. Check GitHub Releases and try again."
        } else beginDownload(apkUrl)
    }

    override fun onResume() {
        super.onResume()
        if (permissionRequestPending) {
            permissionRequestPending = false
            if (canInstallPackages()) apkFile?.let(::openInstaller)
            else error = "Allow StudyLock to install updates, then tap Install update again."
        }
    }

    private fun beginDownload(url: String) {
        if (downloadStarted) return
        downloadStarted = true
        lifecycleScope.launch {
            try {
                status = "Downloading update…"
                val result = withContext(Dispatchers.IO) {
                    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "StudyLock-Android-Updater")
                    }
                    try {
                        check(connection.responseCode in 200..299) { "GitHub could not provide the APK." }
                        val total = connection.contentLengthLong
                        val directory = File(cacheDir, "updates").apply { mkdirs() }
                        val target = File(directory, "studylock-update.apk")
                        connection.inputStream.use { input ->
                            FileOutputStream(target).use { output ->
                                val buffer = ByteArray(64 * 1024)
                                var received = 0L
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    received += count
                                    withContext(Dispatchers.Main) {
                                        if (total > 0) progress = (received.toFloat() / total).coerceIn(0f, 1f)
                                        downloadedBytes = (received / (1024 * 1024)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                                    }
                                }
                            }
                        }
                        target
                    } finally {
                        connection.disconnect()
                    }
                }
                apkFile = result
                progress = 1f
                status = "Download complete"
                startInstaller()
            } catch (e: Exception) {
                error = e.message ?: "The update could not be downloaded. Check your connection and try again."
                status = "Download paused"
                downloadStarted = false
            }
        }
    }

    private fun canInstallPackages(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls()

    private fun startInstaller() {
        val file = apkFile ?: return
        if (!canInstallPackages()) {
            permissionRequestPending = true
            status = "Allow update installs in Android settings, then return here."
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        openInstaller(file)
    }

    private fun openInstaller(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.updates", file)
        startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }
}

@Composable
private fun UpdateDownloadScreen(
    version: String,
    progress: Float,
    downloadedBytes: Int,
    status: String,
    error: String?,
    ready: Boolean,
    onInstall: () -> Unit,
    onRetry: () -> Unit,
) {
    val cards = listOf(
        "die Gewohnheit" to "the habit",
        "Ich lerne jeden Tag." to "I study every day.",
        "Das klappt Schritt für Schritt." to "It works step by step.",
        "eine kleine Pause" to "a short break",
        "Weiter so!" to "Keep it up!",
    )
    var cardIndex by androidx.compose.runtime.remember { mutableIntStateOf(0) }
    LaunchedEffect(ready, error) {
        while (!ready && error == null) {
            delay(3_200)
            cardIndex = (cardIndex + 1) % cards.size
        }
    }
    Box(
        Modifier.fillMaxSize().background(if (LocalLiquidGlass.current) Color.Transparent else MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("A LITTLE GERMAN WHILE YOU WAIT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (LocalLiquidGlass.current) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().then(
                    if (LocalLiquidGlass.current) Modifier.liquidGlassMaterial(RoundedCornerShape(24.dp)) else Modifier,
                ),
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(cards[cardIndex].first, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(cards[cardIndex].second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(if (ready) "Update $version is ready" else "StudyLock update $version", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(error ?: status, style = MaterialTheme.typography.bodyMedium, color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            if (!ready && error == null) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)))
                Spacer(Modifier.height(8.dp))
                Text(if (progress > 0f) "${(progress * 100).toInt()}% · ${downloadedBytes} MB" else "Connecting to GitHub…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (error != null) {
                Button(onClick = onRetry) { Text("Try again") }
            } else {
                Button(onClick = onInstall) { Text("Install update") }
            }
        }
    }
}
