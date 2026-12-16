package com.deutschlock.app.lock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.data.FrictionManager
import com.deutschlock.app.data.QuestionBank
import com.deutschlock.app.data.QuizStatsStore
import com.deutschlock.app.data.RecentQuestionsStore
import com.deutschlock.app.data.UnlockManager
import com.deutschlock.app.data.WrongAnswersStore
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.data.AdaptivePracticeStore
import com.deutschlock.app.data.SchoolQuestionBank
import com.deutschlock.app.widget.DeutschLockWidgetProvider
import com.deutschlock.app.ui.quiz.QuizScreen
import com.deutschlock.app.ui.theme.DeutschLockTheme
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.LiquidGlassBackdrop
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassAmoled
import com.deutschlock.app.ui.theme.LocalLiquidGlassBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * The German quiz that earns unlock time.
 * Pass: grants 15 minutes and opens the locked app.
 * Fail: starts a 10-minute cooldown and returns to the lock screen.
 * Each start counts toward the hourly try limit.
 * Questions come from the level chosen on Home; recently asked questions
 * are avoided, and previously missed ones come back until they stick.
 */
class QuizActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val lockedPackage = intent.getStringExtra(LockActivity.EXTRA_LOCKED_PACKAGE).orEmpty()
        val friction = FrictionManager(this)
        if (!friction.canStartQuiz()) {
            // Cooldown or hourly try limit hit; go back to the lock.
            finish()
            return
        }
        friction.recordQuizAttempt()
        val initialStore = BlockedAppsStore(this)
        com.deutschlock.app.ui.locale.AppLanguage.update(initialStore.appLanguage)
        val profile = ProfileSession.active(this)
        val enabledSubjects = initialStore.enabledSubjects.intersect(profile)
        val subject = intent.getStringExtra(EXTRA_SUBJECT)?.takeIf { it in enabledSubjects } ?: initialStore.activeSubject
        val germanSubject = subject == "German"
        val level = when (initialStore.quizLevel) {
            BlockedAppsStore.LEVEL_A1 -> BlockedAppsStore.LEVEL_A1
            BlockedAppsStore.LEVEL_A2 -> BlockedAppsStore.LEVEL_A2
            BlockedAppsStore.LEVEL_B1 -> BlockedAppsStore.LEVEL_B1
            else -> BlockedAppsStore.LEVEL_MIX
        }
        val recent = RecentQuestionsStore(this)
        val wrong = WrongAnswersStore(this)
        val adaptive = AdaptivePracticeStore(this)
        val target = adaptive.target(subject, default = if (germanSubject) 3 else 2)
        val questions = if (germanSubject) QuestionBank(this).draw(
            count = 10,
            level = level,
            recentIds = recent.recentIds().toSet(),
            dueWrongIds = wrong.dueIds(),
            direction = initialStore.quizDirection.takeIf { initialStore.quizLanguage == BlockedAppsStore.LANGUAGE_ENGLISH },
            targetDifficulty = target,
        ) else SchoolQuestionBank(this).draw(
            subject = subject,
            target = target,
            recentIds = recent.recentIds().toSet(),
            dueWrongIds = wrong.dueIds(),
            count = 10,
        )
        recent.record(questions.map { it.id })
        val unlocks = UnlockManager(this)
        val stats = QuizStatsStore(this)
        var correctIds = mutableListOf<Int>()
        var answeredCount = 0
        var correctCount = 0

        fun recordFinished(passed: Boolean) {
            stats.recordQuiz(passed, correctCount, answeredCount, correctIds)
            DeutschLockWidgetProvider.refreshAll(this)
        }
        setContent {
            val store = initialStore
            CompositionLocalProvider(LocalLayoutDirection provides if (store.quizLanguage == BlockedAppsStore.LANGUAGE_ARABIC || com.deutschlock.app.ui.locale.AppLanguage.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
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
                    Box(
                        Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop)
                            .background(BackgroundDark)
                            .statusBarsPadding(),
                    ) {
                        if (LocalLiquidGlass.current) {
                            LiquidGlassBackdrop(
                                dark = LocalLiquidGlassAmoled.current,
                                backgroundEnabled = store.liquidGlassBackgroundEnabled,
                                backgroundId = store.liquidGlassBackgroundId,
                            )
                        }
                        QuizScreen(
                        questions = questions,
                        direction = store.quizDirection,
                        subject = subject,
                        arabic = store.quizLanguage == BlockedAppsStore.LANGUAGE_ARABIC,
                        french = store.quizLanguage == BlockedAppsStore.LANGUAGE_FRENCH,
                        language = store.quizLanguage,
                        onPassed = {
                            recordFinished(passed = true)
                            unlocks.grantUnlock(lockedPackage)
                            friction.recordPassedQuiz()
                            openLockedApp(lockedPackage)
                        },
                        onFailed = {
                            recordFinished(passed = false)
                            friction.recordFailedQuiz()
                            finish()
                        },
                        onQuestionResult = { question, correct ->
                            stats.recordAnswer(question.id, correct)
                            answeredCount++
                            if (correct) {
                                correctCount++
                                correctIds.add(question.id)
                            }
                            wrong.record(question.id, correct)
                            adaptive.record(subject, question, correct)
                            DeutschLockWidgetProvider.refreshAll(this@QuizActivity)
                        },
                        )
                    }
                }
            }
            }
        }
    }

    companion object { const val EXTRA_SUBJECT = "quiz_subject" }

    private fun openLockedApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        }
        finish()
    }
}
