package com.deutschlock.app.lock

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.graphics.PixelFormat
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.data.SplitPhaseManager
import com.deutschlock.app.data.UnlockManager
import com.deutschlock.app.usage.UsageTracker
import com.deutschlock.app.BuildConfig
import androidx.core.content.ContextCompat

/**
 * Watches which app is in the foreground. When a blocked app passes its daily
 * limit and has no active quiz unlock, the lock screen covers it.
 *
 * Enforcement runs two ways:
 *  - on every foreground change (window-state events), and
 *  - on a timer, so an app that stays in the foreground for a long stretch
 *    is still caught the moment it crosses its limit (or its unlock expires).
 *
 * The decision itself lives in [LockDecision] so it stays unit-testable.
 */
class LockScreenAccessibilityService : AccessibilityService() {

    private val store by lazy { BlockedAppsStore(this) }
    private val unlocks by lazy { UnlockManager(this) }
    private val splitPhases by lazy { SplitPhaseManager(this) }
    private val handler = Handler(Looper.getMainLooper())
    private var phaseOverlay: PhaseOverlayView? = null
    private var phaseTestPackage: String? = null
    private var phaseTestOverlayShown = false
    private var phaseTestReceiverRegistered = false

    private val phaseTestReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val target = intent?.getStringExtra(EXTRA_PHASE_TEST_PACKAGE) ?: return
            if (!BuildConfig.DEBUG || target !in store.blockedPackages) return
            phaseTestPackage = target
            phaseTestOverlayShown = false
            if (foregroundPackage == target) enforceForeground()
        }
    }

    /** Last app seen in the foreground, from window-state events. */
    private var foregroundPackage: String? = null

    private val periodicCheck = object : Runnable {
        override fun run() {
            enforceForeground()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (BuildConfig.DEBUG && !phaseTestReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                phaseTestReceiver,
                IntentFilter(ACTION_TEST_PHASE_RING),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            phaseTestReceiverRegistered = true
        }
        // Recover the real foreground app instead of trusting events from
        // before the (re)bind; without this the first enforcement pass could
        // run against an empty or stale foreground.
        foregroundPackage = UsageTracker.currentForegroundApp(this)
        enforceForeground()
        handler.postDelayed(periodicCheck, CHECK_INTERVAL_MS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        // Track our own app too. While DeutschLock (lock screen or quiz) is on
        // top, no blocked app counts as foreground; if we returned early here,
        // a previously stored blocked app would linger and the periodic check
        // could drag the lock screen back over an in-progress quiz.
        foregroundPackage = packageName
        enforceForeground()
    }

    private fun enforceForeground() {
        val pkg = foregroundPackage ?: return
        if (BuildConfig.DEBUG && pkg == phaseTestPackage) {
            if (!phaseTestOverlayShown) {
                phaseTestOverlayShown = true
                showPhaseOverlay(nextPhase = TEST_PHASE_NUMBER, phaseCount = TEST_PHASE_COUNT)
                handler.postDelayed({
                    phaseTestPackage = null
                    phaseTestOverlayShown = false
                    if (foregroundPackage == pkg) enforceForeground()
                }, PHASE_TEST_DURATION_MS)
            }
            return
        }
        if (pkg == packageName) return
        if (pkg !in store.blockedPackages) return
        val sleeping = isSleepingNow()
        // During sleep hours a quiz unlock does not open the app.
        val unlocked = !sleeping && unlocks.isUnlocked(pkg)
        val dailyLimit = store.dailyLimitMinutes(pkg)
        val splitCount = store.dailyLimitSplits(pkg)
        val nowMillis = System.currentTimeMillis()
        val phase = splitPhases.state(pkg, splitCount, nowMillis)
        val usage = UsageTracker.usageTodayAndBetween(
            this,
            pkg,
            phase.phaseStartedAtMillis,
            nowMillis,
        )
        val used = usage.todayMinutes
        val phaseAllowance = SplitPhaseManager.phaseAllowanceMinutes(dailyLimit, splitCount, phase.phaseNumber)
        val shouldBeginBreak = !phase.isOnBreak && !sleeping && !unlocked && splitCount > 1 &&
            phase.phaseNumber < splitCount && used < dailyLimit && usage.intervalMinutes >= phaseAllowance
        if (shouldBeginBreak) {
            splitPhases.beginBreak(pkg, nowMillis + store.splitBreakMinutes * 60_000L)
        }
        val currentPhase = if (shouldBeginBreak) splitPhases.state(pkg, splitCount, nowMillis) else phase
        val splitPause = !sleeping && !unlocked && splitCount > 1 &&
            (currentPhase.isOnBreak || shouldBeginBreak)
        val nextPhase = (currentPhase.phaseNumber + 1).coerceAtMost(splitCount)
        val nextWindowAt = if (splitPause) currentPhase.breakUntilMillis else 0L
        AppLimitAlertNotifier.notifyIfNeeded(
            context = this,
            store = store,
            packageName = pkg,
            minutesUntilLock = phaseAllowance - usage.intervalMinutes,
            phaseNumber = phase.phaseNumber,
            isSleeping = sleeping,
            isUnlocked = unlocked,
        )
        val lock = LockDecision.shouldLock(
            foregroundPackage = pkg,
            ownPackage = packageName,
            blockedPackages = store.blockedPackages,
            isUnlocked = unlocked,
            usedMinutes = used,
            limitMinutes = dailyLimit,
            isSleeping = sleeping,
        )
        if (lock || splitPause) {
            showLock(pkg, splitPause, nextWindowAt, used >= dailyLimit, currentPhase.phaseNumber, nextPhase, splitCount)
        } else if (!sleeping && !unlocked && splitCount > 1 && splitPhases.consumePhaseOverlay(pkg)) {
            showPhaseOverlay(nextPhase = currentPhase.phaseNumber, phaseCount = splitCount)
        }
    }

    private fun isSleepingNow(): Boolean {
        if (!store.sleepEnabled) return false
        val cal = java.util.Calendar.getInstance()
        val minuteOfDay = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
            cal.get(java.util.Calendar.MINUTE)
        return com.deutschlock.app.sleep.SleepLogic.isSleepTime(
            minuteOfDay,
            store.sleepStartMinutes,
            store.sleepEndMinutes,
        )
    }

    private fun showLock(
        packageName: String,
        splitPause: Boolean,
        nextWindowAt: Long,
        dailyLimitReached: Boolean,
        phaseNumber: Int,
        nextPhaseNumber: Int,
        phaseCount: Int,
    ) {
        val intent = Intent(this, LockActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            .putExtra(LockActivity.EXTRA_LOCKED_PACKAGE, packageName)
            .putExtra(LockActivity.EXTRA_SPLIT_PAUSE, splitPause)
            .putExtra(LockActivity.EXTRA_SPLIT_RESUME_AT, nextWindowAt)
            .putExtra(LockActivity.EXTRA_DAILY_LIMIT_REACHED, dailyLimitReached)
            .putExtra(LockActivity.EXTRA_PHASE_NUMBER, phaseNumber)
            .putExtra(LockActivity.EXTRA_NEXT_PHASE_NUMBER, nextPhaseNumber)
            .putExtra(LockActivity.EXTRA_PHASE_COUNT, phaseCount)
        startActivity(intent)
    }

    private fun showPhaseOverlay(nextPhase: Int, phaseCount: Int) {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        phaseOverlay?.let { runCatching { wm.removeView(it) } }
        val view = PhaseOverlayView(this, nextPhase, phaseCount) {
            phaseOverlay?.let { runCatching { wm.removeView(it) } }
            phaseOverlay = null
        }
        phaseOverlay = view
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        runCatching { wm.addView(view, params) }.onFailure { phaseOverlay = null }
    }

    override fun onDestroy() {
        handler.removeCallbacks(periodicCheck)
        if (phaseTestReceiverRegistered) {
            runCatching { unregisterReceiver(phaseTestReceiver) }
            phaseTestReceiverRegistered = false
        }
        phaseTestPackage = null
        phaseOverlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).let { wm -> runCatching { wm.removeView(it) } } }
        phaseOverlay = null
        super.onDestroy()
    }

    override fun onInterrupt() {}

    companion object {
        const val ACTION_TEST_PHASE_RING = "com.deutschlock.app.action.TEST_PHASE_RING"
        const val EXTRA_PHASE_TEST_PACKAGE = "phase_test_package"
        private const val TEST_PHASE_NUMBER = 3
        private const val TEST_PHASE_COUNT = 5
        private const val PHASE_TEST_DURATION_MS = 2_200L
        // Usage limits are measured in whole minutes; a 30s safety check keeps
        // expiry enforcement responsive without repeatedly scanning all daily events.
        private const val CHECK_INTERVAL_MS = 30_000L
    }
}
