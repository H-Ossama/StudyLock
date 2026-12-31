package com.deutschlock.app.ui.apps

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import com.deutschlock.app.ui.locale.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.ui.theme.AppConfirmDialog
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.BrandVioletSoft
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.SurfaceBorder
import com.deutschlock.app.ui.theme.SurfaceDark
import com.deutschlock.app.ui.theme.TimerAmber
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.DoneIconButton
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.liquidGlassMaterial
import com.deutschlock.app.ui.theme.RulingLabel
import com.deutschlock.app.util.rememberAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
)

private enum class AppFilter(val label: String) {
    ALL("All"),
    INSTALLED("Installed"),
    SYSTEM("System"),
    SELECTED("Selected"),
}

@Composable
fun AppPickerScreen(
    store: BlockedAppsStore,
    query: String,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
    bottomOverlayPadding: Dp = 0.dp,
    inlineSearch: Boolean = false,
) {
    val context = LocalContext.current
    val appsState by produceState<List<InstalledApp>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcherIntent, 0)
                .map {
                    val packageName = it.activityInfo.packageName
                    val flags = try {
                        pm.getApplicationInfo(packageName, 0).flags
                    } catch (_: Exception) {
                        0
                    }
                    InstalledApp(
                        packageName = packageName,
                        label = it.loadLabel(pm).toString(),
                        isSystem = flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }
    }
    val apps = appsState.orEmpty()
    val initialBlocked = remember { store.blockedPackages }
    var blocked by remember { mutableStateOf(initialBlocked) }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var systemAppToConfirm by remember { mutableStateOf<InstalledApp?>(null) }
    var showUnconfirmedDialog by remember { mutableStateOf(false) }
    val hasUnconfirmedChanges = blocked != initialBlocked

    fun confirmAndDone() {
        if (hasUnconfirmedChanges) store.blockedPackages = blocked
        onDone()
    }

    fun toggle(packageName: String) {
        blocked = if (packageName in blocked) blocked - packageName else blocked + packageName
    }

    fun requestToggle(app: InstalledApp) {
        if (app.isSystem && app.packageName !in blocked) systemAppToConfirm = app else toggle(app.packageName)
    }

    BackHandler {
        if (hasUnconfirmedChanges) showUnconfirmedDialog = true else onDone()
    }

    val blockedSystemApps = apps.filter { it.packageName in blocked && it.isSystem }
    val visible = apps
        .filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
        .filter {
            when (filter) {
                AppFilter.ALL -> true
                AppFilter.INSTALLED -> !it.isSystem
                AppFilter.SYSTEM -> it.isSystem
                AppFilter.SELECTED -> it.packageName in blocked
            }
        }

    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    Scaffold(containerColor = if (LocalLiquidGlass.current) androidx.compose.ui.graphics.Color.Transparent else com.deutschlock.app.ui.theme.BackgroundDark) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Apps", style = MaterialTheme.typography.headlineSmall, color = OnSurfaceLight)
                    Text("Choose what you want to limit", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim)
                }
                DoneIconButton(onClick = { confirmAndDone() })
            }
            Hairline()
            Spacer(Modifier.height(14.dp))
            RulingLabel("01", "App library")
            Spacer(Modifier.height(8.dp))
            Text("${blocked.size} selected", style = MaterialTheme.typography.titleMedium, color = BrandViolet)
            if (inlineSearch) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search installed apps") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandViolet, unfocusedBorderColor = SurfaceBorder, focusedTextColor = OnSurfaceLight, unfocusedTextColor = OnSurfaceLight, cursorColor = BrandViolet),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AppFilter.entries.forEach { f -> FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) }) }
            }
            if (blockedSystemApps.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("System apps selected", style = MaterialTheme.typography.titleSmall, color = TimerAmber)
                    Text("${blockedSystemApps.joinToString { it.label }} came with your phone. Core apps can affect important phone features. Remove any selection from the Selected filter.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
                }
            }
            if (visible.isEmpty()) Text(
                when {
                    appsState == null -> "Loading apps…"
                    query.isBlank() -> "No apps in this filter."
                    else -> "No apps match \"$query\"."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceDim,
                modifier = Modifier.padding(vertical = 16.dp),
            )

            LazyColumn(
                Modifier.weight(1f).then(
                    if (LocalLiquidGlass.current && visible.isNotEmpty()) {
                        Modifier.liquidGlassMaterial(MaterialTheme.shapes.large).padding(horizontal = 16.dp)
                    } else Modifier
                ),
                contentPadding = PaddingValues(bottom = bottomOverlayPadding + imeBottom + if (LocalLiquidGlass.current) 8.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(visible, key = { it.packageName }) { app ->
                    val selected = app.packageName in blocked
                    Row(Modifier.fillMaxWidth().height(64.dp).clickable { requestToggle(app) }, verticalAlignment = Alignment.CenterVertically) {
                        val icon = rememberAppIcon(app.packageName)
                        if (icon != null) Image(icon, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(38.dp).clip(MaterialTheme.shapes.small))
                        else Box(Modifier.size(38.dp).background(BrandVioletSoft, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) { Text(app.label.take(1), color = BrandViolet, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, color = OnSurfaceLight)
                            if (app.isSystem) Text("System app", style = MaterialTheme.typography.labelSmall, color = TimerAmber)
                        }
                        Checkbox(checked = selected, onCheckedChange = { requestToggle(app) }, colors = CheckboxDefaults.colors(checkedColor = BrandViolet, uncheckedColor = OnSurfaceDim))
                    }
                    Hairline()
                }
            }
        }
    }

    systemAppToConfirm?.let { app ->
        AppConfirmDialog(
            title = "Limit ${app.label}?",
            message = "This app came with your phone. Limiting a system app may affect core features. You can remove it later from Apps → Selected.",
            confirmLabel = "Add app",
            dismissLabel = "Cancel",
            icon = Icons.Rounded.WarningAmber,
            onConfirm = { toggle(app.packageName); systemAppToConfirm = null },
            onDismiss = { systemAppToConfirm = null },
        )
    }

    if (showUnconfirmedDialog) {
        AppConfirmDialog(
            title = "Unconfirmed changes",
            message = "You didn't confirm your app changes. Do you want to discard them or confirm them?",
            confirmLabel = "Confirm",
            dismissLabel = "Discard",
            icon = Icons.Rounded.Edit,
            onConfirm = { showUnconfirmedDialog = false; confirmAndDone() },
            onDismiss = { showUnconfirmedDialog = false; onDone() },
            onDismissRequest = { showUnconfirmedDialog = false },
        )
    }
}
