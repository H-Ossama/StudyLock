package com.deutschlock.app.ui.home

import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.deutschlock.app.ui.locale.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.data.UnlockManager
import com.deutschlock.app.data.QuizStatsStore
import com.deutschlock.app.data.QuestionBank
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.data.AdaptivePracticeStore
import com.deutschlock.app.stats.StatsLogic
import com.deutschlock.app.sleep.SleepLogic
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.AppSwitch
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.LiquidGlassGroup
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.liquidGlassMaterial
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.SurfaceElevated
import com.deutschlock.app.ui.theme.SurfaceDark
import com.deutschlock.app.ui.theme.TimerAmber
import com.deutschlock.app.ui.theme.TimerGreen
import com.deutschlock.app.ui.theme.TimerRed
import com.deutschlock.app.ui.theme.VerticalRail
import com.deutschlock.app.usage.UsageDisplay
import com.deutschlock.app.usage.UsageTracker
import com.deutschlock.app.util.AccessibilityGate
import com.deutschlock.app.util.rememberAppIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

private data class BlockedAppRow(
    val packageName: String,
    val label: String,
    val minutesUsed: Int,
    val dailyLimitMinutes: Int,
    val unlocked: Boolean,
    val unlockMinutesLeft: Int,
    val dailyMinutes: Map<String, Int>,
)

private const val USAGE_REFRESH_MS = 30_000L
private const val MOTION_MS = 220

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun HomeScreen(
    store: BlockedAppsStore,
    onPickApps: () -> Unit,
    onEditApp: (String) -> Unit,
    onOpenStats: () -> Unit,
    bottomOverlayPadding: Dp = 0.dp,
    appControlsRevision: Int = 0,
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(USAGE_REFRESH_MS)
            refreshTick++
        }
    }

    val hasUsageAccess = remember(refreshTick) { UsageTracker.hasUsageAccess(context) }
    val hasAccessibility = remember(refreshTick) { AccessibilityGate.isServiceEnabled(context) }
    val quizLevel = remember(refreshTick) { store.quizLevel }
    val rowsState by produceState<List<BlockedAppRow>?>(null, refreshTick, appControlsRevision, store.blockedPackages) {
        val packages = store.blockedPackages
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val unlocks = UnlockManager(context)
            val appRows = packages.map { packageName ->
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
                } catch (_: PackageManager.NameNotFoundException) {
                    packageName
                }
                val unlocked = unlocks.isUnlocked(packageName)
                BlockedAppRow(
                    packageName = packageName,
                    label = label,
                    minutesUsed = UsageTracker.minutesUsedToday(context, packageName),
                    dailyLimitMinutes = store.dailyLimitMinutes(packageName),
                    unlocked = unlocked,
                    unlockMinutesLeft = if (unlocked) (unlocks.remainingSeconds(packageName) / 60).toInt() + 1 else 0,
                    dailyMinutes = UsageTracker.dailyMinutes(context, packageName, 7),
                )
            }.sortedBy { it.label.lowercase() }
            if (UsageTracker.hasUsageAccess(context)) UsageTracker.markUsageChecked(context)
            appRows
        }
    }
    val rows = rowsState.orEmpty()
    val lastUsageCheck = remember(rowsState, refreshTick) { UsageTracker.lastUsageCheckMillis(context) }
    val totalLimit = rows.sumOf { it.dailyLimitMinutes }
    val totalUsed = rows.sumOf { it.minutesUsed }
    val totalFraction = if (totalLimit > 0) (totalUsed.toFloat() / totalLimit).coerceIn(0f, 1f) else 0f
    val isOver = UsageDisplay.isOver(totalUsed, totalLimit)
    val reachedLimit = totalLimit > 0 && totalUsed == totalLimit
    val dayFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayKeys = remember { (0 until 7).map { offset -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }.time.let(dayFormat::format) } }
    val streak = if (rows.isEmpty() || !hasUsageAccess) 0 else StatsLogic.currentStreak(dayKeys.map { day -> rows.all { (it.dailyMinutes[day] ?: 0) < it.dailyLimitMinutes } })
    val quizStats = remember { QuizStatsStore(context) }
    val questionCount = remember { QuestionBank(context).all().size }

    Scaffold(containerColor = if (LocalLiquidGlass.current) androidx.compose.ui.graphics.Color.Transparent else BackgroundDark) { innerPadding ->
        LazyColumn(Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 14.dp, bottom = bottomOverlayPadding + 16.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()), style = MaterialTheme.typography.labelLarge, color = OnSurfaceDim)
                        Text("Today", style = MaterialTheme.typography.headlineLarge, color = OnSurfaceLight, fontWeight = FontWeight.Bold)
                    }
                }
                StreakCard(streak, rows.isNotEmpty(), hasUsageAccess)
                Spacer(Modifier.height(14.dp))
                UsageCard(totalUsed, totalLimit, totalFraction, isOver, reachedLimit, rows.size, rowsState == null, hasUsageAccess, hasAccessibility, lastUsageCheck) {
                    if (!hasUsageAccess) context.startActivity(UsageTracker.usageAccessSettingsIntent()) else context.startActivity(AccessibilityGate.settingsIntent())
                }
                AnimatedVisibility(visible = !hasUsageAccess || !hasAccessibility, enter = fadeIn(tween(MOTION_MS)) + expandVertically(tween(MOTION_MS)), exit = fadeOut(tween(MOTION_MS / 2)) + shrinkVertically(tween(MOTION_MS / 2))) {
                    Column(Modifier.padding(top = 8.dp)) {
                        if (!hasUsageAccess) PermissionNotice("Allow usage access", "Needed to measure app time.", "Grant access") { context.startActivity(UsageTracker.usageAccessSettingsIntent()) }
                        if (!hasAccessibility) PermissionNotice("Turn on app blocking", "Needed to enforce your limits.", "Open settings") { context.startActivity(AccessibilityGate.settingsIntent()) }
                    }
                }
                SectionHeader("Your apps", "Daily use compared with each limit", "Edit", onPickApps)
                if (rows.isEmpty()) EmptyApps(onPickApps)
            }
            items(rows, key = { it.packageName }) { app -> HomeAppRow(app, onClick = { onEditApp(app.packageName) }) }
            item {
                if (store.enabledSubjects.size == 1 && "German" in store.enabledSubjects) {
                    SectionHeader("German practice", "A little progress every day", "Stats", onOpenStats)
                    PracticeCard(quizStats.questionsPracticed, questionCount, quizStats.answersCorrect, quizStats.answersTotal)
                    Text("Question level", style = MaterialTheme.typography.titleSmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    QuizLevelRow(selected = quizLevel, onSelect = { store.quizLevel = it; refreshTick++ })
                } else {
                    SectionHeader("Study practice", "Choose a subject for your next challenge", "Stats", onOpenStats)
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        store.enabledSubjects.sorted().forEach { subject ->
                            FilterChip(selected = store.activeSubject == subject, onClick = { store.activeSubject = subject; refreshTick++ }, label = { Text(subject) })
                        }
                    }
                    val target = remember(refreshTick, store.activeSubject) { AdaptivePracticeStore(context).target(store.activeSubject) }
                    Text("${store.activeSubject} · challenge ${target}/5", style = MaterialTheme.typography.titleSmall, color = OnSurfaceLight, modifier = Modifier.padding(top = 8.dp))
                    Text("Questions adjust gradually as you answer. Missed ideas return in later rounds.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 4.dp))
                }
                SectionHeader("Your routine", "Make room for focused time")
                Column(Modifier.fillMaxWidth().liquidGlassMaterial(MaterialTheme.shapes.large).padding(horizontal = 20.dp, vertical = 10.dp)) {
                    SleepModeSection(store, refreshTick) { refreshTick++ }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = OnSurfaceLight, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
        }
        if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action, color = BrandViolet) }
    }
}

@Composable
private fun StreakCard(streak: Int, hasApps: Boolean, hasUsageAccess: Boolean) {
    val shape = MaterialTheme.shapes.extraLarge
    Row(
        Modifier.fillMaxWidth()
            .then(if (LocalLiquidGlass.current) Modifier.liquidGlassMaterial(shape) else Modifier.clip(shape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(BrandViolet.copy(alpha = .18f), SurfaceDark))))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(BrandViolet.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = if (streak > 0) BrandViolet else OnSurfaceDim, modifier = Modifier.size(34.dp))
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text("CURRENT STREAK", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim, fontWeight = FontWeight.SemiBold, letterSpacing = .8.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(if (hasApps) "$streak" else "—", style = MaterialTheme.typography.displaySmall, color = OnSurfaceLight, fontWeight = FontWeight.Bold)
                Text(if (streak == 1) " day" else " days", style = MaterialTheme.typography.titleMedium, color = OnSurfaceDim, modifier = Modifier.padding(bottom = 7.dp))
            }
            Text(when { !hasApps -> "Choose apps to start your streak"; !hasUsageAccess -> "Allow usage access to see your streak"; streak == 0 -> "A fresh start begins today"; else -> "You’re staying within your limits" }, style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
        }
    }
}

@Composable
private fun UsageCard(used: Int, limit: Int, fraction: Float, over: Boolean, atLimit: Boolean, appCount: Int, loading: Boolean, hasUsageAccess: Boolean, hasAccessibility: Boolean, lastUsageCheck: Long, onSetup: () -> Unit) {
    val checkedLabel = if (lastUsageCheck == 0L) "Not checked yet" else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(lastUsageCheck))
    Column(Modifier.fillMaxWidth().liquidGlassMaterial(MaterialTheme.shapes.extraLarge).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(MaterialTheme.shapes.medium).background(BrandViolet.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = BrandViolet, modifier = Modifier.size(21.dp))
            }
            Text("Screen time", style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight, modifier = Modifier.weight(1f).padding(start = 10.dp))
            Text(if (hasUsageAccess && hasAccessibility) "● Active" else "Setup needed", style = MaterialTheme.typography.labelMedium, color = if (hasUsageAccess && hasAccessibility) TimerGreen else TimerAmber)
        }
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.Bottom) {
            Text(UsageDisplay.formatDuration(used), style = MaterialTheme.typography.displaySmall, color = when { over -> TimerRed; atLimit -> TimerAmber; else -> OnSurfaceLight }, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 7.dp)) {
                Text(if (limit > 0) UsageDisplay.formatDuration((limit - used).coerceAtLeast(0)) else "—", style = MaterialTheme.typography.titleMedium, color = if (over) TimerRed else OnSurfaceLight, fontWeight = FontWeight.SemiBold)
                Text(if (over) "OVER LIMIT" else "REMAINING", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
            }
        }
        UsageMeasure(fraction, over, atLimit)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (loading) "Updating activity…" else "$appCount ${if (appCount == 1) "app" else "apps"} tracked", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.weight(1f))
            if (!hasUsageAccess || !hasAccessibility) TextButton(onClick = onSetup) { Text("Set up", color = BrandViolet) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Usage access", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
            Text(if (hasUsageAccess) "Connected" else "Off", style = MaterialTheme.typography.labelSmall, color = if (hasUsageAccess) TimerGreen else TimerAmber)
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("App blocking", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
            Text(if (hasAccessibility) "Connected" else "Off", style = MaterialTheme.typography.labelSmall, color = if (hasAccessibility) TimerGreen else TimerAmber)
        }
        Text("Last usage check: $checkedLabel", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun PracticeCard(practiced: Int, total: Int, correct: Int, answers: Int) {
    Column(Modifier.fillMaxWidth().liquidGlassMaterial(MaterialTheme.shapes.large).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(MaterialTheme.shapes.medium).background(TimerGreen.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = TimerGreen, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("Words practiced", style = MaterialTheme.typography.titleSmall, color = OnSurfaceLight)
                Text("$practiced of $total questions answered correctly", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
            }
            Text("${if (answers == 0) 0 else correct * 100 / answers}%", style = MaterialTheme.typography.titleMedium, color = BrandViolet, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(SurfaceElevated)) {
            if (total > 0 && practiced > 0) Box(Modifier.fillMaxWidth((practiced.toFloat() / total).coerceIn(0f, 1f)).height(5.dp).background(TimerGreen, CircleShape))
        }
    }
}

@Composable
private fun UsageMeasure(fraction: Float, over: Boolean, atLimit: Boolean) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "Daily usage progress",
    )
    val trackColor = SurfaceElevated
    val activeColor = when {
        over -> TimerRed
        atLimit -> TimerAmber
        else -> BrandViolet
    }
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        val centerY = size.height / 2f
        drawLine(trackColor, androidx.compose.ui.geometry.Offset(0f, centerY), androidx.compose.ui.geometry.Offset(size.width, centerY), strokeWidth = 3.dp.toPx())
        val fill = size.width * animatedFraction
        if (fill > 0f) drawLine(activeColor, androidx.compose.ui.geometry.Offset(0f, centerY), androidx.compose.ui.geometry.Offset(fill, centerY), strokeWidth = 3.dp.toPx())
        if (fraction > 0f) drawLine(activeColor, androidx.compose.ui.geometry.Offset(fill, centerY - 7.dp.toPx()), androidx.compose.ui.geometry.Offset(fill, centerY + 7.dp.toPx()), strokeWidth = 1.dp.toPx())
    }
}

@Composable
private fun BlockingStatus(active: Boolean, appCount: Int) {
    val color = if (active) TimerGreen else TimerAmber
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(9.dp))
        AnimatedContent(
            targetState = active,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
            label = "Blocking readiness",
            modifier = Modifier.weight(1f),
        ) { isActive ->
            Text(if (isActive) "Blocking is active" else "Blocking needs setup", style = MaterialTheme.typography.titleSmall, color = color)
        }
        Text("$appCount ${if (appCount == 1) "app" else "apps"}", style = MaterialTheme.typography.labelMedium, color = OnSurfaceDim)
    }
}

@Composable
private fun PermissionNotice(title: String, detail: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = OnSurfaceLight)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
        }
        TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(action, color = BrandViolet) }
    }
}

@Composable
private fun EmptyApps(onPickApps: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Text("Choose apps to see their daily use and set limits.", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onPickApps, colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)) { Text("Choose apps") }
    }
}

@Composable
private fun HomeAppRow(app: BlockedAppRow, onClick: () -> Unit) {
    val over = UsageDisplay.isOver(app.minutesUsed, app.dailyLimitMinutes)
    val atLimit = !over && app.minutesUsed >= app.dailyLimitMinutes
    val status = UsageDisplay.appStatus(app.minutesUsed, app.dailyLimitMinutes, app.unlocked, app.unlockMinutesLeft, UnlockManager.UNLOCK_MINUTES)
    val fraction = (app.minutesUsed.toFloat() / app.dailyLimitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(fraction, tween(280, easing = FastOutSlowInEasing), label = "${app.label} daily limit")
    val statusColor = when {
        app.unlocked -> TimerGreen
        over -> TimerRed
        atLimit -> TimerAmber
        else -> OnSurfaceDim
    }

    val glass = LocalLiquidGlass.current
    Column(
        Modifier.fillMaxWidth()
            .then(if (glass) Modifier.padding(bottom = 10.dp).liquidGlassMaterial(MaterialTheme.shapes.large) else Modifier)
            .clickable(role = Role.Button, onClickLabel = "Edit ${app.label} controls", onClick = onClick)
            .padding(
                horizontal = if (glass) 16.dp else 0.dp,
                vertical = if (glass) 12.dp else 8.dp,
            ),
    ) {
        Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            val icon = rememberAppIcon(app.packageName)
            if (icon != null) Image(icon, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(36.dp).clip(MaterialTheme.shapes.small))
            else Box(Modifier.size(36.dp).background(SurfaceElevated, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
                Text(app.label.take(1), color = BrandViolet, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(app.label, style = MaterialTheme.typography.titleSmall, color = OnSurfaceLight, maxLines = 1)
                AnimatedContent(
                    targetState = status,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(100)) },
                    label = "${app.label} limit status",
                ) { currentStatus ->
                    Text(currentStatus, style = MaterialTheme.typography.bodySmall, color = statusColor, maxLines = 2)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${UsageDisplay.formatDuration(app.minutesUsed)} / ${UsageDisplay.formatDuration(app.dailyLimitMinutes)}", style = MaterialTheme.typography.titleSmall, color = if (over) TimerRed else OnSurfaceLight, fontWeight = FontWeight.SemiBold)
                Text("USED / LIMIT", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim, textAlign = TextAlign.End)
            }
        }
        Spacer(Modifier.height(7.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(SurfaceElevated)) {
            if (animatedFraction > 0f) {
                Box(Modifier.fillMaxWidth(animatedFraction).height(5.dp).background(if (over || atLimit) statusColor else BrandViolet, CircleShape))
            }
        }
    }
    if (!glass) Hairline()
}

@Composable
private fun QuizLevelRow(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(BlockedAppsStore.LEVEL_A1 to "A1", BlockedAppsStore.LEVEL_A2 to "A2", BlockedAppsStore.LEVEL_B1 to "B1", BlockedAppsStore.LEVEL_MIX to "Mixed").forEach { (level, label) ->
            FilterChip(selected = selected == level, onClick = { onSelect(level) }, label = { Text(label) })
        }
    }
}

@Composable
private fun SleepModeSection(store: BlockedAppsStore, refreshTick: Int, onChanged: () -> Unit) {
    val enabled = remember(refreshTick) { store.sleepEnabled }
    val start = remember(refreshTick) { store.sleepStartMinutes }
    val end = remember(refreshTick) { store.sleepEndMinutes }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Sleep hours", style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight)
            Text(if (enabled) "${SleepLogic.formatTime(start)} to ${SleepLogic.formatTime(end)} · quizzes paused" else "Optional quiet hours, with quizzes paused", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
        }
        AppSwitch(checked = enabled, onCheckedChange = { store.sleepEnabled = it; onChanged() })
    }
    AnimatedVisibility(
        visible = enabled,
        enter = fadeIn(tween(MOTION_MS)) + expandVertically(tween(MOTION_MS)),
        exit = fadeOut(tween(MOTION_MS / 2)) + shrinkVertically(tween(MOTION_MS / 2)),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            if (maxWidth < 390.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TimeStepper("From", start) { store.sleepStartMinutes = it; onChanged() }
                    TimeStepper("Until", end) { store.sleepEndMinutes = it; onChanged() }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    TimeStepper("From", start) { store.sleepStartMinutes = it; onChanged() }
                    TimeStepper("Until", end) { store.sleepEndMinutes = it; onChanged() }
                }
            }
        }
    }
}

@Composable
private fun TimeStepper(label: String, minutes: Int, onStep: (Int) -> Unit) {
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = OnSurfaceDim)
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.OutlinedButton(onClick = { onStep(SleepLogic.step(minutes, -SleepLogic.STEP_MINUTES)) }) { Text("−") }
        AnimatedContent(
            targetState = SleepLogic.formatTime(minutes),
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
            label = "$label sleep time",
        ) { time ->
            Text(time, style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight, modifier = Modifier.padding(horizontal = 8.dp))
        }
        androidx.compose.material3.OutlinedButton(onClick = { onStep(SleepLogic.step(minutes, SleepLogic.STEP_MINUTES)) }) { Text("+") }
    }
}
