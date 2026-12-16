package com.deutschlock.app.lock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.deutschlock.app.data.FrictionManager
import com.deutschlock.app.data.QuickPeekManager
import com.deutschlock.app.data.QuickPeekLogic
import com.deutschlock.app.data.UnlockManager
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.ui.lock.LockScreen
import com.deutschlock.app.ui.theme.DeutschLockTheme
import com.deutschlock.app.ui.theme.LiquidGlassBackdrop
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassAmoled
import com.deutschlock.app.ui.theme.LocalLiquidGlassBackdrop
import com.deutschlock.app.ui.theme.BackgroundDark
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Full-screen lock shown over a blocked app. Back stays inside the lock.
 * singleTask: a second blocked app reuses this instance through onNewIntent,
 * so the displayed package is state, not a one-time read.
 */
class LockActivity : ComponentActivity() {

    private lateinit var friction: FrictionManager
    private lateinit var quickPeeks: QuickPeekManager
    private val cooldownSeconds = mutableLongStateOf(0L)
    private val triesLeft = mutableIntStateOf(0)
    private val lockedPackage = mutableStateOf("")
    private val sleepMode = mutableStateOf(false)
    private val sleepEndLabel = mutableStateOf("")
    private val splitPause = mutableStateOf(false)
    private val splitResumeAtMillis = mutableLongStateOf(0L)
    private val dailyLimitReached = mutableStateOf(false)
    private val phaseNumber = mutableIntStateOf(1)
    private val nextPhaseNumber = mutableIntStateOf(2)
    private val phaseCount = mutableIntStateOf(1)
    private val quickPeekUsesLeft = mutableIntStateOf(QuickPeekLogic.MAX_USES_PER_DAY)
    private val quickPeekCooldownSeconds = mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        friction = FrictionManager(this)
        quickPeeks = QuickPeekManager(this)
        val initialStore = com.deutschlock.app.data.BlockedAppsStore(this)
        com.deutschlock.app.ui.locale.AppLanguage.update(initialStore.appLanguage)
        lockedPackage.value = intent.getStringExtra(EXTRA_LOCKED_PACKAGE).orEmpty()
        readSplitState(intent)
        refreshFriction()
        setContent {
            val store = initialStore
            CompositionLocalProvider(LocalLayoutDirection provides if (com.deutschlock.app.ui.locale.AppLanguage.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            DeutschLockTheme(
                dark = store.darkTheme,
                liquidGlass = store.liquidGlassTheme,
                amoled = store.liquidGlassAmoled,
                glassFrost = store.liquidGlassFrost,
                glassDistortion = store.liquidGlassDistortion,
            ) {
                SideEffect {
                    val isDarkCanvas = if (store.liquidGlassTheme) store.liquidGlassAmoled else store.darkTheme
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDarkCanvas
                        isAppearanceLightNavigationBars = !isDarkCanvas
                    }
                }
                val backdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdrop) {
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                        if (LocalLiquidGlass.current) {
                            LiquidGlassBackdrop(
                                dark = LocalLiquidGlassAmoled.current,
                                backgroundEnabled = store.liquidGlassBackgroundEnabled,
                                backgroundId = store.liquidGlassBackgroundId,
                            )
                        } else {
                            Box(Modifier.fillMaxSize().background(BackgroundDark))
                        }
                        LockScreen(
                    lockedPackage = lockedPackage.value,
                    cooldownSeconds = cooldownSeconds.longValue,
                    triesLeft = triesLeft.intValue,
                    sleepMode = sleepMode.value,
                    sleepEndLabel = sleepEndLabel.value,
                    splitPause = splitPause.value,
                    splitResumeAtMillis = splitResumeAtMillis.longValue,
                    dailyLimitReached = dailyLimitReached.value,
                    phaseNumber = phaseNumber.intValue,
                    nextPhaseNumber = nextPhaseNumber.intValue,
                    phaseCount = phaseCount.intValue,
                    quickPeekUsesLeft = quickPeekUsesLeft.intValue,
                    quickPeekCooldownSeconds = quickPeekCooldownSeconds.longValue,
                    subjects = initialStore.enabledSubjects.toList().sorted(),
                    initialSubject = initialStore.activeSubject,
                    onTakeQuiz = { subject ->
                        if (friction.canStartQuiz()) {
                            startActivity(
                                Intent(this@LockActivity, QuizActivity::class.java)
                                    .putExtra(EXTRA_LOCKED_PACKAGE, lockedPackage.value)
                                    .putExtra(QuizActivity.EXTRA_SUBJECT, subject)
                            )
                        }
                    },
                    onQuickPeek = {
                        val packageName = lockedPackage.value
                        if (!sleepMode.value && quickPeeks.tryUse()) {
                            UnlockManager(this@LockActivity).grantUnlock(packageName, QuickPeekLogic.DURATION_MINUTES)
                            openLockedApp(packageName)
                        } else {
                            refreshQuickPeek()
                        }
                    },
                    onRefreshQuickPeek = { refreshQuickPeek() },
                    onResumeApp = { openLockedApp(lockedPackage.value) },
                    onGoHome = {
                        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        startActivity(home)
                        finish()
                    },
                        )
                    }
                }
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val packageName = intent.getStringExtra(EXTRA_LOCKED_PACKAGE).orEmpty()
        if (packageName.isNotEmpty()) {
            lockedPackage.value = packageName
        }
        readSplitState(intent)
        refreshFriction()
    }

    private fun readSplitState(intent: Intent) {
        splitPause.value = intent.getBooleanExtra(EXTRA_SPLIT_PAUSE, false)
        splitResumeAtMillis.longValue = intent.getLongExtra(EXTRA_SPLIT_RESUME_AT, 0L)
        dailyLimitReached.value = intent.getBooleanExtra(EXTRA_DAILY_LIMIT_REACHED, false)
        phaseNumber.intValue = intent.getIntExtra(EXTRA_PHASE_NUMBER, 1)
        nextPhaseNumber.intValue = intent.getIntExtra(EXTRA_NEXT_PHASE_NUMBER, phaseNumber.intValue + 1)
        phaseCount.intValue = intent.getIntExtra(EXTRA_PHASE_COUNT, 1)
    }

    override fun onResume() {
        super.onResume()
        refreshFriction()
    }

    private fun refreshFriction() {
        cooldownSeconds.longValue = friction.cooldownRemainingSeconds()
        triesLeft.intValue = friction.triesRemaining()
        val store = com.deutschlock.app.data.BlockedAppsStore(this)
        val cal = java.util.Calendar.getInstance()
        val minuteOfDay = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
            cal.get(java.util.Calendar.MINUTE)
        sleepMode.value = store.sleepEnabled &&
            com.deutschlock.app.sleep.SleepLogic.isSleepTime(
                minuteOfDay,
                store.sleepStartMinutes,
                store.sleepEndMinutes,
            )
        sleepEndLabel.value =
            com.deutschlock.app.sleep.SleepLogic.formatTime(store.sleepEndMinutes)
        refreshQuickPeek()
    }

    private fun refreshQuickPeek() {
        val state = quickPeeks.availability()
        quickPeekUsesLeft.intValue = state.usesLeftToday
        quickPeekCooldownSeconds.longValue = state.cooldownRemainingSeconds
    }

    private fun openLockedApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        }
        finish()
    }

    @Deprecated("Lock screen swallows back presses on purpose")
    override fun onBackPressed() {
        // Stay locked. Leaving is only possible via the quiz or the home button.
    }

    companion object {
        const val EXTRA_LOCKED_PACKAGE = "locked_package"
        const val EXTRA_SPLIT_PAUSE = "split_pause"
        const val EXTRA_SPLIT_RESUME_AT = "split_resume_at"
        const val EXTRA_DAILY_LIMIT_REACHED = "daily_limit_reached"
        const val EXTRA_PHASE_NUMBER = "phase_number"
        const val EXTRA_NEXT_PHASE_NUMBER = "next_phase_number"
        const val EXTRA_PHASE_COUNT = "phase_count"
    }
}
