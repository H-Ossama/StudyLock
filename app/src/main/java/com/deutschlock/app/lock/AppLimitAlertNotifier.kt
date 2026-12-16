package com.deutschlock.app.lock

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.deutschlock.app.MainActivity
import com.deutschlock.app.data.BlockedAppsStore

/** Sends at most one local warning per app per day as the user approaches its limit. */
object AppLimitAlertNotifier {
    private const val CHANNEL_ID = "app_limit_alerts"

    fun notifyIfNeeded(
        context: Context,
        store: BlockedAppsStore,
        packageName: String,
        minutesUntilLock: Int,
        phaseNumber: Int,
        isSleeping: Boolean,
        isUnlocked: Boolean,
    ) {
        val leadMinutes = store.limitAlertMinutes(packageName)
        if (leadMinutes <= 0 || isSleeping || isUnlocked ||
            store.hasSentLimitAlertToday(packageName, phaseNumber)
        ) return

        if (minutesUntilLock <= 0 || minutesUntilLock > leadMinutes) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "App limit reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "A reminder shortly before an app reaches its daily allowance."
                },
            )
        }

        val appLabel = try {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(packageName, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            "This app"
        }
        val openApp = PendingIntent.getActivity(
            context,
            packageName.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$minutesUntilLock ${if (minutesUntilLock == 1) "minute" else "minutes"} left")
            .setContentText("$appLabel is nearing its next access limit.")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setColor(0xFFFF9F0A.toInt())
            .build()

        manager.notify(packageName.hashCode(), notification)
        store.markLimitAlertSent(packageName, phaseNumber)
    }
}
