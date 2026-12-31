package com.deutschlock.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import com.deutschlock.app.ui.locale.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.widget.DeutschLockWidgetProvider
import com.deutschlock.app.ui.apps.AppPickerScreen
import com.deutschlock.app.ui.apps.GlassBottomSearchBar
import com.deutschlock.app.ui.apps.ThemedBottomSearchBar
import com.deutschlock.app.ui.home.HomeScreen
import com.deutschlock.app.ui.limits.LimitsScreen
import com.deutschlock.app.ui.limits.AppControlSheet
import com.deutschlock.app.ui.settings.SettingsScreen
import com.deutschlock.app.ui.onboarding.WelcomeScreen
import com.deutschlock.app.ui.onboarding.SchoolSetupScreen
import com.deutschlock.app.ui.onboarding.PermissionsSetupScreen
import com.deutschlock.app.ui.locale.AppLanguage
import com.deutschlock.app.ui.locale.localized
import com.deutschlock.app.ui.feedback.FeedbackScreen
import com.deutschlock.app.ui.stats.StatsScreen
import com.deutschlock.app.ui.updates.WhatsNewDialog
import com.deutschlock.app.ui.theme.ApplySystemBarAppearance
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.DeutschLockTheme
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.LiquidGlassBackdrop
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassBackdrop
import com.deutschlock.app.ui.theme.LocalLiquidGlassAmoled
import com.deutschlock.app.ui.theme.LocalLiquidGlassFrost
import com.deutschlock.app.ui.theme.LocalLiquidGlassDistortion
import com.deutschlock.app.update.UpdateManager
import com.deutschlock.app.update.UpdateActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.SurfaceDark

private enum class Screen(val label: String) {
    SchoolSetup("Study setup"), PermissionSetup("Permissions"), Welcome("Welcome"), Home("Today"), PickApps("Apps"), Limits("Limits"), Stats("Stats"), Settings("Settings"),
}

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_WIDGET_SCREEN = "widget_screen" }

    override fun onResume() {
        super.onResume()
        DeutschLockWidgetProvider.refreshAll(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateManager.schedule(this)
        enableEdgeToEdge()
        val store = BlockedAppsStore(this)
        AppLanguage.update(store.appLanguage)
        setContent {
            var darkTheme by remember { mutableStateOf(store.darkTheme) }
            var liquidGlass by remember { mutableStateOf(store.liquidGlassTheme) }
            var glassAmoled by remember { mutableStateOf(store.liquidGlassAmoled) }
            var glassBackgroundEnabled by remember { mutableStateOf(store.liquidGlassBackgroundEnabled) }
            var glassBackgroundId by remember { mutableStateOf(store.liquidGlassBackgroundId) }
            var glassFrostPreference by remember { mutableStateOf(store.liquidGlassFrost) }
            var glassDistortionPreference by remember { mutableStateOf(store.liquidGlassDistortion) }
            var appLanguage by remember { mutableStateOf(store.appLanguage) }
            var quizDirection by remember { mutableStateOf(store.quizDirection) }
            var onboardingStep by remember { mutableIntStateOf(0) }
            var showFeedback by remember { mutableStateOf(false) }
            var showWhatsNew by remember {
                mutableStateOf(
                    store.lastSeenVersionCode != BuildConfig.VERSION_CODE &&
                        store.subjectsConfigured &&
                        store.permissionsSetupComplete &&
                        store.onboardingComplete,
                )
            }
            val dismissWhatsNew = {
                store.lastSeenVersionCode = BuildConfig.VERSION_CODE
                showWhatsNew = false
            }
            val darkCanvas = if (liquidGlass) glassAmoled else darkTheme
            ApplySystemBarAppearance(window, darkCanvas)
            CompositionLocalProvider(LocalLayoutDirection provides if (AppLanguage.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            DeutschLockTheme(
                dark = darkTheme,
                liquidGlass = liquidGlass,
                amoled = glassAmoled,
                glassFrost = glassFrostPreference,
                glassDistortion = glassDistortionPreference,
            ) {
                var screen by remember {
                    mutableStateOf(
                        when {
                            !store.subjectsConfigured -> Screen.SchoolSetup
                            !store.permissionsSetupComplete -> Screen.PermissionSetup
                            intent.getStringExtra(EXTRA_WIDGET_SCREEN) == "Stats" -> Screen.Stats
                            store.onboardingComplete -> Screen.Home
                            else -> Screen.Welcome
                        },
                    )
                }
                var editingAppPackage by remember { mutableStateOf<String?>(null) }
                var appControlsRevision by remember { mutableIntStateOf(0) }
                var appSearchQuery by remember { mutableStateOf("") }
                BackHandler(enabled = screen !in setOf(Screen.Home, Screen.Welcome, Screen.SchoolSetup, Screen.PermissionSetup) && editingAppPackage == null) { screen = Screen.Home }
                val expanded = LocalConfiguration.current.screenWidthDp >= 600
                val glassEnabled = LocalLiquidGlass.current
                val destinations = if (glassEnabled) {
                    listOf(
                        Screen.Home to Icons.Rounded.Home,
                        Screen.Limits to Icons.Rounded.Tune,
                        Screen.Stats to Icons.Rounded.BarChart,
                        Screen.Settings to Icons.Rounded.Settings,
                    )
                } else {
                    listOf(
                        Screen.Home to Icons.Filled.Home,
                        Screen.Limits to Icons.Filled.Tune,
                        Screen.Stats to Icons.Filled.BarChart,
                        Screen.Settings to Icons.Filled.Settings,
                    )
                }
                val amoledEnabled = LocalLiquidGlassAmoled.current
                val glassFrost = LocalLiquidGlassFrost.current
                val glassDistortion = LocalLiquidGlassDistortion.current
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdrop) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                    if (glassEnabled) LiquidGlassBackdrop(
                        dark = amoledEnabled,
                        backgroundEnabled = glassBackgroundEnabled,
                        backgroundId = glassBackgroundId,
                    )
                    if (showFeedback) {
                        FeedbackScreen(onBack = { showFeedback = false })
                    } else {
                    Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = if (glassEnabled) Color.Transparent else BackgroundDark,
                    bottomBar = {
                        if (!glassEnabled && !expanded && screen != Screen.PickApps && screen !in setOf(Screen.SchoolSetup, Screen.PermissionSetup, Screen.Welcome)) {
                            Column {
                                Hairline()
                                NavigationBar(
                                    containerColor = SurfaceDark,
                                    contentColor = OnSurfaceDim,
                                    tonalElevation = 0.dp,
                                ) {
                                    destinations.forEach { (destination, icon) ->
                                        val selected = screen == destination
                                        val markerWidth by animateDpAsState(
                                            targetValue = if (selected) 24.dp else 0.dp,
                                            animationSpec = tween(durationMillis = 180),
                                            label = "${destination.label} selection marker",
                                        )
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { screen = destination },
                                            icon = { Icon(icon, contentDescription = null) },
                                            label = {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(destination.label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                                    Spacer(Modifier.height(3.dp))
                                                    Box(
                                                        Modifier.width(markerWidth).height(2.dp).clip(CircleShape)
                                                            .background(if (selected) BrandViolet else Color.Transparent),
                                                    )
                                                }
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = BrandViolet,
                                                selectedTextColor = BrandViolet,
                                                indicatorColor = Color.Transparent,
                                                unselectedIconColor = OnSurfaceDim,
                                                unselectedTextColor = OnSurfaceDim,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    val glassContentPadding = if (
                        glassEnabled && !expanded && screen !in setOf(Screen.SchoolSetup, Screen.PermissionSetup, Screen.Welcome)
                    ) {
                        96.dp
                    } else {
                        0.dp
                    }
                    Row(Modifier.fillMaxSize().padding(innerPadding)) {
                        if (expanded && screen !in setOf(Screen.SchoolSetup, Screen.PermissionSetup, Screen.Welcome)) {
                            NavigationRail(containerColor = if (glassEnabled) Color.Transparent else SurfaceDark, contentColor = OnSurfaceDim) {
                                destinations.forEach { (destination, icon) ->
                                    val selected = screen == destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { screen = destination },
                                        icon = { Icon(icon, contentDescription = null) },
                                        label = { Text(destination.label) },
                                        alwaysShowLabel = true,
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = BrandViolet,
                                            selectedTextColor = BrandViolet,
                                            indicatorColor = Color.Transparent,
                                            unselectedIconColor = OnSurfaceDim,
                                            unselectedTextColor = OnSurfaceDim,
                                        ),
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.fillMaxSize().widthIn(max = 840.dp)) {
                            when (screen) {
                                Screen.SchoolSetup -> SchoolSetupScreen(
                                    store = store,
                                    onFinish = { screen = Screen.PermissionSetup },
                                )
                                Screen.PermissionSetup -> PermissionsSetupScreen(
                                    onContinue = {
                                        store.permissionsSetupComplete = true
                                        screen = if (store.onboardingComplete) Screen.Home else Screen.Welcome
                                    },
                                )
                                Screen.Welcome -> WelcomeScreen(
                                    step = onboardingStep,
                                    language = appLanguage,
                                    darkTheme = darkTheme,
                                    liquidGlass = liquidGlass,
                                    direction = quizDirection,
                                    onLanguage = { selected ->
                                        appLanguage = selected
                                        store.appLanguage = selected
                                        AppLanguage.update(selected)
                                    },
                                    onTheme = { dark, glass ->
                                        darkTheme = dark
                                        liquidGlass = glass
                                        glassAmoled = false
                                        store.darkTheme = dark
                                        store.liquidGlassTheme = glass
                                        store.liquidGlassAmoled = false
                                    },
                                    onDirection = { selected -> quizDirection = selected; store.quizDirection = selected },
                                    onBack = { onboardingStep = (onboardingStep - 1).coerceAtLeast(0) },
                                    onContinue = {
                                        if (onboardingStep < 1) onboardingStep++
                                        else {
                                            store.onboardingComplete = true
                                            store.lastSeenVersionCode = BuildConfig.VERSION_CODE
                                            screen = Screen.Home
                                        }
                                    },
                                    onSkip = {
                                        store.onboardingComplete = true
                                        store.lastSeenVersionCode = BuildConfig.VERSION_CODE
                                        screen = Screen.Home
                                    },
                                )
                                Screen.Home -> HomeScreen(
                                    store = store,
                                    onPickApps = { appSearchQuery = ""; screen = Screen.PickApps },
                                    onEditApp = { editingAppPackage = it },
                                    appControlsRevision = appControlsRevision,
                                    onOpenStats = { screen = Screen.Stats },
                                    bottomOverlayPadding = glassContentPadding,
                                )
                                Screen.PickApps -> AppPickerScreen(
                                    store = store,
                                    query = appSearchQuery,
                                    onQueryChange = { appSearchQuery = it },
                                    onDone = { appSearchQuery = ""; screen = Screen.Home },
                                    bottomOverlayPadding = if (expanded) 0.dp else 96.dp,
                                    inlineSearch = expanded,
                                )
                                Screen.Limits -> LimitsScreen(
                                    store = store,
                                    onDone = { screen = Screen.Home },
                                    onPickApps = { appSearchQuery = ""; screen = Screen.PickApps },
                                    onEditApp = { editingAppPackage = it },
                                    appControlsRevision = appControlsRevision,
                                    bottomOverlayPadding = glassContentPadding,
                                )
                                Screen.Stats -> StatsScreen(store = store, bottomOverlayPadding = glassContentPadding)
                                Screen.Settings -> SettingsScreen(
                                    store = store,
                                    bottomOverlayPadding = glassContentPadding,
                                    onThemeChanged = { darkTheme = it },
                                    onLiquidGlassChanged = { liquidGlass = it },
                                    onLiquidGlassAmoledChanged = { glassAmoled = it },
                                    onLiquidGlassBackgroundEnabledChanged = { glassBackgroundEnabled = it },
                                    onLiquidGlassBackgroundIdChanged = { glassBackgroundId = it },
                                    onCheckForUpdates = { checkForUpdates() },
                                    onLiquidGlassFrostChanged = { glassFrostPreference = it },
                                    onLiquidGlassDistortionChanged = { glassDistortionPreference = it },
                                    onLanguageChanged = { selected -> appLanguage = selected; store.appLanguage = selected; AppLanguage.update(selected) },
                                    onQuizDirectionChanged = { selected -> quizDirection = selected; store.quizDirection = selected },
                                )
                            }
                            }
                        }
                    }
                }
                    }
                    }
                    if (!showFeedback && !expanded && screen !in setOf(Screen.SchoolSetup, Screen.PermissionSetup, Screen.Welcome)) {
                        when {
                            screen == Screen.PickApps && glassEnabled -> GlassBottomSearchBar(
                                backdrop = backdrop,
                                query = appSearchQuery,
                                onQueryChange = { appSearchQuery = it },
                                dark = amoledEnabled,
                                frost = glassFrost,
                                distortion = glassDistortion,
                            )
                            screen == Screen.PickApps -> ThemedBottomSearchBar(
                                query = appSearchQuery,
                                onQueryChange = { appSearchQuery = it },
                            )
                            else -> if (glassEnabled) GlassBottomNavigationBar(
                                backdrop = backdrop,
                                items = listOf(
                                    Screen.Home to Icons.Rounded.Home,
                                    Screen.Limits to Icons.Rounded.Tune,
                                    Screen.Stats to Icons.Rounded.BarChart,
                                    Screen.Settings to Icons.Rounded.Settings,
                                ),
                                selected = screen,
                                dark = amoledEnabled,
                                frost = glassFrost,
                                distortion = glassDistortion,
                                onSelect = { screen = it },
                            )
                        }
                    }
                    if (!showFeedback) editingAppPackage?.let { packageName ->
                        AppControlSheet(
                            packageName = packageName,
                            store = store,
                            onDismiss = { editingAppPackage = null },
                            onSave = {
                                appControlsRevision++
                                editingAppPackage = null
                            },
                        )
                    }
                    if (showWhatsNew) {
                        WhatsNewDialog(
                            onDone = dismissWhatsNew,
                            onStar = {
                                openExternal(
                                    AppLinks.GITHUB_REPO,
                                    localized("No browser found to open GitHub."),
                                )
                            },
                            onFeedback = {
                                dismissWhatsNew()
                                showFeedback = true
                            },
                            onDismissRequest = dismissWhatsNew,
                        )
                    }
                }
                }
            }
            }
        }
    }

    private fun openExternal(url: String, fallbackMessage: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, fallbackMessage, Toast.LENGTH_LONG).show()
        }
    }

    private fun checkForUpdates() {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { UpdateManager.latestRelease() } }
            result.onSuccess { release ->
                if (release == null) {
                    Toast.makeText(this@MainActivity, "StudyLock is up to date.", Toast.LENGTH_SHORT).show()
                } else {
                    startActivity(
                        Intent(this@MainActivity, UpdateActivity::class.java)
                            .putExtra(UpdateManager.EXTRA_VERSION, release.version)
                            .putExtra(UpdateManager.EXTRA_APK_URL, release.url),
                    )
                }
            }.onFailure {
                Toast.makeText(this@MainActivity, "Couldn't check GitHub Releases. Try again later.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
private fun GlassBottomNavigationBar(
    backdrop: LayerBackdrop,
    items: List<Pair<Screen, ImageVector>>,
    selected: Screen,
    dark: Boolean,
    frost: Int,
    distortion: Int,
    onSelect: (Screen) -> Unit,
) {
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val capsuleShape = RoundedCornerShape(percent = 50)
    val selectionShape = RoundedCornerShape(percent = 50)
    Box(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().widthIn(max = 620.dp).padding(bottom = 10.dp)
                .height(76.dp),
        ) {
            // Keep the capsule's clipped backdrop on its own layer. drawBackdrop clips its
            // layout layer to the capsule shape, so putting the lens inside that layer cuts
            // the held lens off at the capsule edges.
            Box(
                Modifier
                    .fillMaxSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { capsuleShape },
                    effects = {
                        val frostAmount = frost.coerceIn(0, 100) / 100f
                        val distortionAmount = distortion.coerceIn(0, 100) / 100f
                        blur(2f + 30f * frostAmount)
                        vibrancy()
                        lens(
                            refractionHeight = 22f + 10f * distortionAmount,
                            refractionAmount = 24f + 16f * distortionAmount,
                            depthEffect = true,
                            chromaticAberration = distortionAmount >= 0.86f,
                        )
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.8f) },
                    onDrawSurface = {
                        val frostAmount = frost.coerceIn(0, 100) / 100f
                        val tintAlpha = 0.05f + 0.36f * frostAmount
                        drawRect((if (dark) Color(0xFF10141B) else Color.White).copy(alpha = tintAlpha))
                    },
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.68f), Color.White.copy(alpha = 0.08f))),
                    capsuleShape,
                ),
            )
            val slotWidth = maxWidth / items.size
            val density = LocalDensity.current
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val centeredTopPx = with(density) { 4.dp.roundToPx() }
            var dragging by remember { mutableStateOf(false) }
            var rawDragPositionPx by remember { mutableFloatStateOf(0f) }
            var hoveredIndex by remember { mutableIntStateOf(selectedIndex) }
            val selectLatest by rememberUpdatedState(onSelect)
            val tabInteractions = items.map { (destination, _) ->
                val source = remember(destination) { MutableInteractionSource() }
                val isPressed by source.collectIsPressedAsState()
                source to isPressed
            }
            val pressedIndex = tabInteractions.indexOfFirst { it.second }
            val heldIndex = when {
                dragging -> hoveredIndex
                pressedIndex >= 0 -> pressedIndex
                else -> selectedIndex
            }
            val isHeld = dragging || pressedIndex >= 0
            val restingIndex = if (dragging) selectedIndex else heldIndex
            val indicatorPosition by animateFloatAsState(
                targetValue = slotWidthPx * restingIndex,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 480f,
                ),
                label = "Liquid Glass lens position",
            )
            val heldScale by animateFloatAsState(
                targetValue = if (isHeld) 1.25f else 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                label = "Liquid Glass lens lift",
            )

            Box(
                Modifier
                    // Read drag state in the layer block. Pointer moves update only this
                    // layer's translation instead of recomposing and remeasuring the bar.
                    .graphicsLayer {
                        val minimum = 0f
                        val maximum = slotWidthPx * (items.size - 1)
                        val fingerPosition = rawDragPositionPx
                        translationX = if (dragging) {
                            when {
                                fingerPosition < minimum -> minimum + (fingerPosition - minimum) * 0.22f
                                fingerPosition > maximum -> maximum + (fingerPosition - maximum) * 0.22f
                                else -> fingerPosition
                            }
                        } else {
                            indicatorPosition
                        }
                        translationY = centeredTopPx.toFloat()
                        // Keep the transform outside drawBackdrop's clipped layer so the
                        // held lens can visibly grow beyond its original bounds.
                        scaleX = heldScale
                        scaleY = heldScale
                    }
                    .width(slotWidth)
                    .height(68.dp)
                    // This indicator moves on every spring frame. Sampling, blurring,
                    // and refracting the full backdrop while it moves caused visible
                    // jank on navigation; keep the motion transform-only instead.
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.18f else 0.48f),
                                Color.White.copy(alpha = if (dark) 0.08f else 0.26f),
                            ),
                        ),
                        selectionShape,
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f)),
                        ),
                        selectionShape,
                    )
                    .clip(selectionShape),
            )

            Row(
                Modifier
                    .fillMaxSize()
                    .clip(capsuleShape)
                    .pointerInput(slotWidthPx, items) {
                        detectHorizontalDragGestures(
                            onDragStart = { position ->
                                dragging = true
                                rawDragPositionPx = position.x - slotWidthPx / 2f
                                hoveredIndex = (position.x / slotWidthPx).toInt().coerceIn(items.indices)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                rawDragPositionPx += dragAmount
                                hoveredIndex = ((rawDragPositionPx + slotWidthPx / 2f) / slotWidthPx)
                                    .toInt().coerceIn(items.indices)
                            },
                            onDragEnd = {
                                selectLatest(items[hoveredIndex].first)
                                dragging = false
                            },
                            onDragCancel = { dragging = false },
                        )
                    },
            ) {
                items.forEachIndexed { index, (destination, icon) ->
                    val isSelected = destination == selected
                    val selectedColor = if (dark) Color(0xFFA9C9FF) else Color(0xFF1769AA)
                    val contentColor = if (isSelected) {
                        selectedColor
                    } else if (dark) {
                        Color.White.copy(alpha = 0.86f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                interactionSource = tabInteractions[index].first,
                                indication = null,
                                onClick = { onSelect(destination) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(25.dp),
                            tint = contentColor,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = destination.label,
                        style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

}
