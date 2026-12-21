package com.deutschlock.app.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.deutschlock.app.BuildConfig
import com.deutschlock.app.R
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import org.json.JSONObject

internal data class ReleaseApk(val version: String, val url: String)

internal object UpdateManager {
    private const val REPOSITORY = "H-Ossama/StudyLock"
    const val EXTRA_APK_URL = "update_apk_url"
    const val EXTRA_VERSION = "update_version"
    private const val CHANNEL_ID = "app_updates"

    fun schedule(context: Context) {
        val manager = WorkManager.getInstance(context)
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        manager.enqueueUniqueWork(
            "check-studylock-update-now",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<UpdateCheckWorker>().setConstraints(constraints).build(),
        )
        manager.enqueueUniquePeriodicWork(
            "check-studylock-update-daily",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build(),
        )
    }

    fun latestRelease(): ReleaseApk? {
        val connection = (URL("https://api.github.com/repos/$REPOSITORY/releases/latest").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "StudyLock-Android-Updater")
        }
        try {
            if (connection.responseCode !in 200..299) return null
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = release.optString("tag_name")
            if (!isNewer(tag, BuildConfig.VERSION_NAME)) return null
            val assets = release.optJSONArray("assets") ?: return null
            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) && !name.contains("unsigned", ignoreCase = true) && url.startsWith("https://github.com/")) {
                    return ReleaseApk(tag, url)
                }
            }
            return null
        } finally {
            connection.disconnect()
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        fun versionNumbers(value: String): List<Int>? = Regex("(\\d+)\\.(\\d+)\\.(\\d+)").find(value)
            ?.groupValues?.drop(1)?.mapNotNull(String::toIntOrNull)
        val remoteParts = versionNumbers(remote) ?: return false
        val localParts = versionNumbers(local) ?: return false
        for (i in 0..2) {
            val comparison = remoteParts[i].compareTo(localParts[i])
            if (comparison != 0) return comparison > 0
        }
        return false
    }

    fun notifyUpdate(context: Context, release: ReleaseApk) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "StudyLock updates", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = Intent(context, UpdateActivity::class.java)
            .putExtra(EXTRA_APK_URL, release.url)
            .putExtra(EXTRA_VERSION, release.version)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = android.app.PendingIntent.getActivity(
            context, 710, open,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_notification)
            .setContentTitle("StudyLock ${release.version} is ready")
            .setContentText("Tap to download and install the update.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(710, notification)
    }
}

class UpdateCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        UpdateManager.latestRelease()?.let { UpdateManager.notifyUpdate(applicationContext, it) }
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}
