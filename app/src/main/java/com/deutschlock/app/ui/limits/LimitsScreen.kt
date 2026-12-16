package com.deutschlock.app.ui.limits

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import com.deutschlock.app.ui.locale.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.RulingLabel
import com.deutschlock.app.ui.theme.SurfaceDark
import com.deutschlock.app.ui.theme.TimerRed
import com.deutschlock.app.ui.theme.VerticalRail
import com.deutschlock.app.ui.theme.liquidGlassMaterial
import com.deutschlock.app.ui.theme.AddAppIconButton
import com.deutschlock.app.ui.theme.DoneIconButton
import com.deutschlock.app.usage.UsageDisplay
import com.deutschlock.app.usage.UsageTracker
import com.deutschlock.app.util.rememberAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LimitsScreen(
    store: BlockedAppsStore,
    onDone: () -> Unit,
    onPickApps: () -> Unit,
    onEditApp: (String) -> Unit,
    bottomOverlayPadding: Dp = 0.dp,
    appControlsRevision: Int = 0,
) {
    val context = LocalContext.current
    val pm = context.packageManager
    var blockedPackages by remember { mutableStateOf(store.blockedPackages) }
    val blocked = blockedPackages.sorted()
    var isEditingApps by remember { mutableStateOf(false) }
    fun labelFor(packageName: String): String = try {
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) { packageName }

    Scaffold(containerColor = if (LocalLiquidGlass.current) Color.Transparent else BackgroundDark) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily limits", style = MaterialTheme.typography.headlineSmall, color = OnSurfaceLight)
                    Text("Choose a daily allowance for each app", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim)
                }
                AddAppIconButton(onClick = onPickApps)
                Spacer(Modifier.width(4.dp))
                DoneIconButton(onClick = {
                    if (isEditingApps) isEditingApps = false else onDone()
                })
            }
            Hairline()
            Spacer(Modifier.height(14.dp))
            RulingLabel("01", "Time allowances")
            Spacer(Modifier.height(12.dp))
            if (blocked.isEmpty()) {
                Text("No apps selected yet. Open Apps to choose what you want to limit.", style = MaterialTheme.typography.bodyLarge, color = OnSurfaceDim, modifier = Modifier.padding(vertical = 16.dp))
            }
            LazyColumn(
                Modifier.weight(1f).then(
                    if (LocalLiquidGlass.current && blocked.isNotEmpty()) {
                        Modifier.liquidGlassMaterial(MaterialTheme.shapes.large).padding(horizontal = 12.dp)
                    } else Modifier
                ),
                contentPadding = PaddingValues(bottom = bottomOverlayPadding + if (LocalLiquidGlass.current) 8.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(blocked, key = { it }) { packageName ->
                    val limit = store.dailyLimitMinutes(packageName)
                    val splitCount = store.dailyLimitSplits(packageName)
                    val alertMinutes = store.limitAlertMinutes(packageName)
                    val usedToday by produceState(
                        initialValue = 0,
                        packageName,
                        appControlsRevision,
                    ) {
                        value = withContext(Dispatchers.IO) {
                            UsageTracker.minutesUsedToday(context, packageName)
                        }
                    }
                    val over = UsageDisplay.isOver(usedToday, limit)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                role = Role.Button,
                                onClickLabel = "Edit ${labelFor(packageName)} controls",
                                onLongClickLabel = "Choose apps to remove",
                                onClick = { if (!isEditingApps) onEditApp(packageName) },
                                onLongClick = { isEditingApps = true },
                            )
                            .heightIn(min = 76.dp)
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icon = rememberAppIcon(packageName)
                        val iconRotation = remember(packageName) { Animatable(0f) }
                        LaunchedEffect(isEditingApps) {
                            if (isEditingApps) {
                                while (true) {
                                    iconRotation.animateTo(2f, tween(110))
                                    iconRotation.animateTo(-2f, tween(110))
                                }
                            } else {
                                iconRotation.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 500f))
                            }
                        }
                        Box(
                            Modifier
                                .size(42.dp)
                                .rotate(iconRotation.value),
                        ) {
                            if (icon != null) Image(icon, contentDescription = labelFor(packageName), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                            if (isEditingApps) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopStart)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(OnSurfaceDim)
                                        .clickable(role = Role.Button, onClickLabel = "Remove ${labelFor(packageName)} from limits") {
                                            val updatedPackages = blockedPackages - packageName
                                            blockedPackages = updatedPackages
                                            store.blockedPackages = updatedPackages
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Remove ${labelFor(packageName)}", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(labelFor(packageName), style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight)
                            Text(
                                when {
                                    over -> "$usedToday min used · over allowance"
                                    splitCount > 1 -> "$usedToday min used · $splitCount phases"
                                    else -> "$usedToday min used today"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (over) TimerRed else OnSurfaceDim,
                            )
                            Text(
                                if (alertMinutes > 0) "Alert ${alertMinutes} min before limit" else "No advance alert",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceDim,
                            )
                        }
                        VerticalRail(Modifier.height(48.dp))
                        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${limit}m", style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight, fontWeight = FontWeight.SemiBold)
                            Text("PER DAY", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim, textAlign = TextAlign.Center)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = OnSurfaceDim, modifier = Modifier.padding(start = 4.dp))
                    }
                    Hairline()
                }
            }
            if (blocked.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Hairline()
                Row(
                    Modifier.fillMaxWidth().padding(
                        top = 14.dp,
                        bottom = if (bottomOverlayPadding > 0.dp) bottomOverlayPadding else 14.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (blocked.isEmpty()) "Choose an app to set a limit" else "Add another app to your limits", style = MaterialTheme.typography.titleSmall, color = OnSurfaceLight)
                        Text("Each app gets its own daily allowance.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
                    }
                    TextButton(onClick = onPickApps) { Text("Choose apps", color = BrandViolet) }
                }
            }
        }
    }
}
