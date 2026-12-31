package com.deutschlock.app.ui.limits

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.deutschlock.app.ui.locale.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.lock.SplitScheduleLogic
import com.deutschlock.app.data.SplitPhaseManager
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.LocalStatusColors
import com.deutschlock.app.util.rememberAppIcon
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import kotlin.math.abs

private val EditorSurface: Color @Composable get() = MaterialTheme.colorScheme.surface
private val EditorGroup: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
private val EditorRule: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
private val EditorText: Color @Composable get() = MaterialTheme.colorScheme.onSurface
private val EditorSecondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val EditorOrange: Color @Composable get() = MaterialTheme.colorScheme.primary
private val EditorGreen: Color @Composable get() = LocalStatusColors.current.success

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppControlSheet(
    packageName: String,
    store: BlockedAppsStore,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    var sheetDragOffset by remember { mutableFloatStateOf(0f) }
    var sheetIsDragging by remember { mutableStateOf(false) }
    var snapBackJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val pm = context.packageManager
    val appLabel = remember(packageName) {
        try {
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
    }
    val icon = rememberAppIcon(packageName)
    val initialSplitCount = remember(packageName) { store.dailyLimitSplits(packageName) }
    val initialAllowance = remember(packageName) {
        store.dailyLimitMinutes(packageName).coerceIn(BlockedAppsStore.MIN_LIMIT_MINUTES, BlockedAppsStore.MAX_LIMIT_MINUTES)
    }
    var allowance by remember(packageName) { mutableIntStateOf(initialAllowance) }
    var splitCount by remember(packageName) { mutableIntStateOf(initialSplitCount) }
    var phaseCounterEnabled by remember(packageName) { mutableStateOf(store.phaseCounterEnabled(packageName)) }
    val recommendedSplits = SplitScheduleLogic.recommendedSplits(packageName, allowance)
    val windowAllowance = SplitPhaseManager.phaseAllowanceMinutes(allowance, splitCount, 1)
    var alertMinutes by remember(packageName) { mutableIntStateOf(store.limitAlertMinutes(packageName)) }
    var alertEnabled by remember(packageName) { mutableStateOf(alertMinutes > 0) }
    var blockingEnabled by remember(packageName) { mutableStateOf(packageName in store.blockedPackages) }
    var alertPermissionDenied by remember { mutableStateOf(false) }
    var alertSettingsRequested by remember { mutableStateOf(false) }
    var notificationsUnavailable by remember {
        mutableStateOf(!notificationsAllowed(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsUnavailable = !notificationsAllowed(context)
                if (!notificationsUnavailable) alertPermissionDenied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        alertPermissionDenied = !granted
        notificationsUnavailable = !granted
        alertEnabled = granted
        if (granted && alertMinutes == 0) alertMinutes = DEFAULT_ALERT_MINUTES
    }

    fun requestAlertPermission() {
        alertSettingsRequested = true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                alertEnabled = true
                if (alertMinutes == 0) alertMinutes = DEFAULT_ALERT_MINUTES
                notificationsUnavailable = false
            } else {
                notificationsUnavailable = true
            }
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                alertEnabled = true
                if (alertMinutes == 0) alertMinutes = DEFAULT_ALERT_MINUTES
                notificationsUnavailable = false
            } else {
                notificationsUnavailable = true
            }
        } else {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ModalBottomSheet(
        modifier = Modifier.graphicsLayer { translationY = sheetDragOffset },
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = EditorSurface,
        scrimColor = Color.Black.copy(alpha = 0.54f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            if (sheetIsDragging) sheetDragOffset = (sheetDragOffset + delta).coerceAtLeast(0f)
                        },
                        onDragStarted = {
                            snapBackJob?.cancel()
                            sheetIsDragging = true
                        },
                        onDragStopped = { velocity ->
                            sheetIsDragging = false
                            val dismissDistance = screenHeightPx * 0.60f
                            val dismiss = sheetDragOffset >= dismissDistance || velocity >= 900f
                            if (dismiss) {
                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                }
                            } else {
                                val start = sheetDragOffset
                                val returnAnimation = Animatable(start)
                                snapBackJob = scope.launch {
                                    returnAnimation.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
                                        initialVelocity = velocity.coerceAtLeast(0f),
                                    ) {
                                        sheetDragOffset = value
                                    }
                                    sheetDragOffset = 0f
                                }
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(width = 36.dp, height = 5.dp).clip(CircleShape).background(Color(0xFF636366)))
            }
        },
    ) {
        val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.80f
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
        ) {
            EditorHeader(
                title = "App controls",
                onCancel = onDismiss,
                onSave = {
                    val alerts = if (alertEnabled && !notificationsUnavailable) alertMinutes.coerceIn(0, BlockedAppsStore.MAX_LIMIT_ALERT_MINUTES) else 0
                    store.setDailyLimitMinutes(packageName, allowance)
                    store.setDailyLimitSplits(packageName, splitCount.coerceAtMost(allowance))
                    store.setPhaseCounterEnabled(packageName, phaseCounterEnabled)
                    store.setLimitAlertMinutes(packageName, alerts)
                    store.blockedPackages = if (blockingEnabled) {
                        store.blockedPackages + packageName
                    } else {
                        store.blockedPackages - packageName
                    }
                    onSave()
                },
            )

            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)))
                } else {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(EditorGroup), contentAlignment = Alignment.Center) {
                        Text(appLabel.take(1), color = EditorText, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(appLabel, style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.SansSerif), color = EditorText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(packageName, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif), color = EditorSecondary, maxLines = 1)
                }
            }

            Text("Daily allowance", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorText, fontWeight = FontWeight.SemiBold)
            Text(formatAllowance(allowance) + " per day", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorOrange, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(EditorSurface),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.88f)
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(EditorGroup),
                )
                val hours = allowance / 60
                val minutes = allowance % 60
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WheelSelector(
                        options = (0..6).toList(),
                        selectedIndex = hours,
                        label = { "%02d".format(it) },
                        modifier = Modifier.weight(1f),
                        onSelected = { hour ->
                            allowance = (hour * 60 + allowance % 60)
                                .coerceIn(BlockedAppsStore.MIN_LIMIT_MINUTES, BlockedAppsStore.MAX_LIMIT_MINUTES)
                        },
                    )
                    Text("h", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorSecondary)
                    WheelSelector(
                        options = (0..59).toList(),
                        selectedIndex = minutes,
                        label = { "%02d".format(it) },
                        modifier = Modifier.weight(1f),
                        onSelected = { minute ->
                            allowance = (allowance / 60 * 60 + minute)
                                .coerceIn(BlockedAppsStore.MIN_LIMIT_MINUTES, BlockedAppsStore.MAX_LIMIT_MINUTES)
                        },
                    )
                    Text("min", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorSecondary)
                    Spacer(Modifier.size(12.dp))
                }
            }

            Text("Access phases", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorText, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
            Text(
                "Divide this app’s daily time into usage phases with a break between them.",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                color = EditorSecondary,
                modifier = Modifier.padding(top = 3.dp),
            )
            EditorGroupCard {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 4.dp)) {
                        Text(if (splitCount == 1) "All at once" else "$splitCount daily splits", style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.SansSerif), color = EditorText)
                        Text(
                            if (splitCount == 1) "Your full daily allowance is available together."
                            else "About $windowAllowance min of use per phase · break length is set in Settings.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                            color = EditorSecondary,
                        )
                    }
                    TextButton(onClick = { splitCount = recommendedSplits }) {
                        Text(if (SplitScheduleLogic.isSocialApp(packageName)) "Social pick · $recommendedSplits" else "Suggested · $recommendedSplits", color = EditorOrange)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (1..SplitScheduleLogic.MAX_SPLITS).filter { it <= allowance }.forEach { splits ->
                        FilterChip(
                            selected = splitCount == splits,
                            onClick = { splitCount = splits },
                            label = { Text(if (splits == 1) "All" else "${splits}×", style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.SansSerif)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EditorOrange.copy(alpha = 0.20f),
                                selectedLabelColor = EditorOrange,
                                labelColor = EditorSecondary,
                            ),
                        )
                    }
                }
                Text(
                    "Each phase counts actual app use. The daily cap stays ${formatAllowance(allowance)}.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                    color = EditorSecondary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                )
            EditorDivider()
            EditorSwitchRow(
                title = "Phase counter",
                subtitle = if (phaseCounterEnabled) "Briefly show the phase number when it changes" else "Do not show the phase counter for this app",
                checked = phaseCounterEnabled,
                onCheckedChange = { phaseCounterEnabled = it },
            )
            }

            EditorGroupCard {
                EditorSwitchRow(
                    title = "App blocking",
                    subtitle = if (blockingEnabled) "Lock when the daily allowance ends" else "This app will not be blocked",
                    checked = blockingEnabled,
                    onCheckedChange = { blockingEnabled = it },
                )
                EditorDivider()
                EditorSwitchRow(
                    title = "Alert before limit",
                    subtitle = if (alertEnabled) "Send a notification before blocking" else "No advance notification",
                    checked = alertEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) requestAlertPermission() else {
                            alertEnabled = false
                            alertMinutes = 0
                            alertPermissionDenied = false
                            alertSettingsRequested = false
                            notificationsUnavailable = !notificationsAllowed(context)
                        }
                    },
                )
                if (alertEnabled) {
                    EditorDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Notify me", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorText, modifier = Modifier.weight(1f))
                        Text(
                            if (alertMinutes > 0) "%02d min before".format(alertMinutes) else "Off",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.SansSerif),
                            color = EditorOrange,
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(EditorSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.fillMaxWidth(0.88f).height(36.dp).clip(CircleShape).background(EditorGroup))
                        WheelSelector(
                            options = (0..BlockedAppsStore.MAX_LIMIT_ALERT_MINUTES).toList(),
                            selectedIndex = alertMinutes.coerceIn(0, BlockedAppsStore.MAX_LIMIT_ALERT_MINUTES),
                            label = { "%02d".format(it) },
                            onSelected = { alertMinutes = it },
                            onSettled = { minutes ->
                                if (minutes == 0) {
                                    alertEnabled = false
                                    alertSettingsRequested = false
                                }
                                else if (alertEnabled && notificationsUnavailable) requestAlertPermission()
                            },
                        )
                    }
                }
            }

            if ((alertMinutes > 0 || alertSettingsRequested) && (alertPermissionDenied || notificationsUnavailable)) {
                Text(
                    "Allow StudyLock notifications in Android settings to receive this warning.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                    color = EditorSecondary,
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                )
                TextButton(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                    },
                ) { Text("Notification settings", color = EditorOrange) }
            }

            Text(
                "Usage resets daily at midnight",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                color = EditorSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun EditorHeader(title: String, onCancel: () -> Unit, onSave: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onCancel, modifier = Modifier.size(48.dp).clip(CircleShape).background(EditorGroup)) {
            Icon(Icons.Rounded.Close, contentDescription = "Discard changes", tint = EditorText, modifier = Modifier.size(22.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif), color = EditorText, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onSave, modifier = Modifier.size(48.dp).clip(CircleShape).background(EditorOrange)) {
            Icon(Icons.Rounded.Check, contentDescription = "Save app controls", tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun WheelSelector(
    options: List<Int>,
    selectedIndex: Int,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    onSelected: (Int) -> Unit,
    onSettled: (Int) -> Unit = {},
) {
    val safeSelectedIndex = selectedIndex.coerceIn(options.indices)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeSelectedIndex)
    val onSelectedState by rememberUpdatedState(onSelected)
    val onSettledState by rememberUpdatedState(onSettled)
    val flingBehavior = rememberSnapFlingBehavior(listState, snapPosition = SnapPosition.Center)

    LaunchedEffect(options) {
        listState.scrollToItem(safeSelectedIndex)
    }

    LaunchedEffect(listState, options) {
        var didScroll = false
        snapshotFlow {
            val layout = listState.layoutInfo
            val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
            val centeredItem = layout.visibleItemsInfo
                .filter { it.index in 2 until options.size + 2 }
                .minByOrNull { abs((it.offset + it.size / 2f) - center) }
                ?.index?.minus(2)
            listState.isScrollInProgress to centeredItem
        }
            .distinctUntilChanged()
            .collect { (scrolling, index) ->
                if (scrolling) {
                    didScroll = true
                    if (index != null) onSelectedState(options[index])
                } else if (didScroll) {
                    if (index != null) {
                        onSelectedState(options[index])
                        onSettledState(options[index])
                    }
                    didScroll = false
                }
            }
    }

    LazyColumn(
        modifier = modifier.height(180.dp),
        state = listState,
        flingBehavior = flingBehavior,
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 0.dp),
    ) {
        itemsIndexed(List(options.size + 4) { it }) { slot, _ ->
            val optionIndex = slot - 2
            if (optionIndex in options.indices) {
                val selected = optionIndex == safeSelectedIndex
                Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label(options[optionIndex]),
                        style = if (selected) {
                            MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.SansSerif)
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.SansSerif)
                        },
                        color = if (selected) EditorText else EditorSecondary.copy(alpha = 0.63f),
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            } else {
                Spacer(Modifier.fillMaxWidth().height(36.dp))
            }
        }
    }
}

@Composable
private fun EditorGroupCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(EditorGroup),
        content = content,
    )
}

@Composable
private fun EditorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.SansSerif), color = EditorText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif), color = EditorSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = EditorGreen,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF636366),
                uncheckedThumbColor = Color(0xFFF5F5F7),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun EditorDivider() {
    Hairline(Modifier.padding(start = 20.dp, end = 20.dp), color = EditorRule)
}

private fun notificationsAllowed(context: android.content.Context): Boolean =
    (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun allowedAlertMinutes(allowance: Int): List<Int> =
    listOf(1, 5, 10, 15).filter { it < allowance }.ifEmpty { listOf(1) }

private fun formatAllowance(minutes: Int): String {
    val hours = minutes / 60
    val remainder = minutes % 60
    return when {
        hours == 0 -> "$remainder min"
        remainder == 0 -> "$hours hr"
        else -> "$hours hr $remainder min"
    }
}

private const val DEFAULT_ALERT_MINUTES = 5
