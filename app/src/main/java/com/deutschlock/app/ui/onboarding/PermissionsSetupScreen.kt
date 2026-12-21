package com.deutschlock.app.ui.onboarding

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.usage.UsageTracker
import com.deutschlock.app.util.AccessibilityGate

@Composable
fun PermissionsSetupScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val usageGranted = remember(refresh) { UsageTracker.hasUsageAccess(context) }
    val blockingGranted = remember(refresh) { AccessibilityGate.isServiceEnabled(context) }
    val notificationsGranted = remember(refresh) { notificationsAllowed(context) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Allow StudyLock to work", style = MaterialTheme.typography.headlineMedium, color = OnSurfaceLight)
        Text(
            "These Android permissions let StudyLock track app time, show its lock screen, and notify you before a limit.",
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurfaceDim,
        )
        PermissionCard(
            title = "Usage access",
            detail = "Measures how long selected apps are in use.",
            granted = usageGranted,
            action = "Open usage access",
            onClick = { context.startActivity(UsageTracker.usageAccessSettingsIntent()) },
        )
        PermissionCard(
            title = "App blocking",
            detail = "Accessibility access lets StudyLock show a lock screen when an app reaches its limit.",
            granted = blockingGranted,
            action = "Open accessibility settings",
            onClick = { context.startActivity(AccessibilityGate.settingsIntent()) },
        )
        PermissionCard(
            title = "Notifications",
            detail = "Allows limit reminders and daily update alerts. You can still continue without them.",
            granted = notificationsGranted,
            action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) "Allow notifications" else "Notification settings",
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(notificationSettingsIntent(context))
                }
            },
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
        Text("You can grant or change these permissions later in Android Settings.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
    }
}

@Composable
private fun PermissionCard(title: String, detail: String, granted: Boolean, action: String, onClick: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight)
                Text(if (granted) "Granted" else "Not granted", style = MaterialTheme.typography.labelMedium, color = if (granted) MaterialTheme.colorScheme.primary else OnSurfaceDim)
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 5.dp, bottom = 10.dp))
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(if (granted) "Manage" else action) }
        }
    }
}

private fun notificationsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return false
    return (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()
}

private fun notificationSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(android.net.Uri.parse("package:${context.packageName}"))
    }
