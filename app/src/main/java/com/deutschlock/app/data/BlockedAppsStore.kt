package com.deutschlock.app.data

import android.content.Context

/** Stores which apps are blocked, their daily limits, and the quiz level. */
class BlockedAppsStore(private val context: Context) {

    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "blocked_apps"), Context.MODE_PRIVATE)

    var blockedPackages: Set<String>
        get() = prefs.getStringSet(KEY_BLOCKED, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_BLOCKED, value).apply()

    fun dailyLimitMinutes(packageName: String): Int =
        prefs.getInt(KEY_LIMIT_PREFIX + packageName, DEFAULT_LIMIT_MINUTES)
            .coerceIn(MIN_LIMIT_MINUTES, MAX_LIMIT_MINUTES)

    fun setDailyLimitMinutes(packageName: String, minutes: Int) {
        prefs.edit().putInt(KEY_LIMIT_PREFIX + packageName, minutes.coerceIn(MIN_LIMIT_MINUTES, MAX_LIMIT_MINUTES)).apply()
    }

    /** Number of usage-based access phases for this app's daily allowance. */
    fun dailyLimitSplits(packageName: String): Int =
        prefs.getInt(KEY_SPLITS_PREFIX + packageName, 1)
            .coerceIn(1, com.deutschlock.app.lock.SplitScheduleLogic.MAX_SPLITS)

    fun setDailyLimitSplits(packageName: String, splits: Int) {
        prefs.edit().putInt(
            KEY_SPLITS_PREFIX + packageName,
            splits.coerceIn(1, com.deutschlock.app.lock.SplitScheduleLogic.MAX_SPLITS),
        ).apply()
    }

    /** Shared recovery break after each usage-based access phase. */
    var splitBreakMinutes: Int
        get() = prefs.getInt(KEY_SPLIT_BREAK_MINUTES, DEFAULT_SPLIT_BREAK_MINUTES)
            .coerceIn(MIN_SPLIT_BREAK_MINUTES, MAX_SPLIT_BREAK_MINUTES)
        set(value) = prefs.edit().putInt(
            KEY_SPLIT_BREAK_MINUTES,
            value.coerceIn(MIN_SPLIT_BREAK_MINUTES, MAX_SPLIT_BREAK_MINUTES),
        ).apply()

    /** Show a brief phase marker when a split phase begins for this app. */
    fun phaseCounterEnabled(packageName: String): Boolean =
        prefs.getBoolean(KEY_PHASE_COUNTER_PREFIX + packageName, true)

    fun setPhaseCounterEnabled(packageName: String, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PHASE_COUNTER_PREFIX + packageName, enabled).apply()
    }

    /** Minutes remaining when the per-app limit warning should be sent; zero disables it. */
    fun limitAlertMinutes(packageName: String): Int =
        prefs.getInt(KEY_LIMIT_ALERT_PREFIX + packageName, DEFAULT_LIMIT_ALERT_MINUTES)
            .coerceIn(0, MAX_LIMIT_ALERT_MINUTES)

    fun setLimitAlertMinutes(packageName: String, minutes: Int) {
        prefs.edit().putInt(KEY_LIMIT_ALERT_PREFIX + packageName, minutes.coerceIn(0, MAX_LIMIT_ALERT_MINUTES)).apply()
    }

    fun hasSentLimitAlertToday(packageName: String): Boolean =
        prefs.getInt(KEY_LIMIT_ALERT_SENT_PREFIX + packageName, 0) == todayKey()

    fun markLimitAlertSent(packageName: String) {
        prefs.edit().putInt(KEY_LIMIT_ALERT_SENT_PREFIX + packageName, todayKey()).apply()
    }

    fun hasSentLimitAlertToday(packageName: String, phaseNumber: Int): Boolean =
        prefs.getInt(limitAlertSentPhaseKey(packageName, phaseNumber), 0) == todayKey()

    fun markLimitAlertSent(packageName: String, phaseNumber: Int) {
        prefs.edit().putInt(limitAlertSentPhaseKey(packageName, phaseNumber), todayKey()).apply()
    }

    private fun limitAlertSentPhaseKey(packageName: String, phaseNumber: Int): String =
        KEY_LIMIT_ALERT_SENT_PREFIX + packageName + "_phase_" + phaseNumber

    /**
     * Sleep mode: while enabled, blocked apps lock during the window
     * regardless of usage, and quizzes are unavailable.
     */
    var sleepEnabled: Boolean
        get() = prefs.getBoolean(KEY_SLEEP_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SLEEP_ENABLED, value).apply()

    /** Window edges as minutes since midnight; may wrap past midnight. */
    var sleepStartMinutes: Int
        get() = prefs.getInt(KEY_SLEEP_START, com.deutschlock.app.sleep.SleepLogic.DEFAULT_START_MINUTES)
        set(value) = prefs.edit().putInt(KEY_SLEEP_START, value).apply()

    var sleepEndMinutes: Int
        get() = prefs.getInt(KEY_SLEEP_END, com.deutschlock.app.sleep.SleepLogic.DEFAULT_END_MINUTES)
        set(value) = prefs.edit().putInt(KEY_SLEEP_END, value).apply()

    /** German level: A1, A2, B1, or mixed. */
    var quizLevel: String
        get() = prefs.getString(KEY_QUIZ_LEVEL, LEVEL_MIX) ?: LEVEL_MIX
        set(value) = prefs.edit().putString(KEY_QUIZ_LEVEL, value).apply()

    var activeSubject: String
        get() {
            val available = ProfileSession.active(context)
            val saved = prefs.getString(KEY_ACTIVE_SUBJECT, null)
            val enabled = enabledSubjects
            return saved?.takeIf { it in available && it in enabled } ?: available.firstOrNull { it in enabled }.orEmpty()
        }
        set(value) { prefs.edit().putString(KEY_ACTIVE_SUBJECT, value).apply() }

    var quizLanguage: String
        get() = prefs.getString(KEY_QUIZ_LANGUAGE, LANGUAGE_ENGLISH) ?: LANGUAGE_ENGLISH
        set(value) = prefs.edit().putString(KEY_QUIZ_LANGUAGE, value).apply()

    var enabledSubjects: Set<String>
        get() = prefs.getStringSet(KEY_ENABLED_SUBJECTS, ProfileSession.active(context).toSet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_ENABLED_SUBJECTS, value).apply()

    var appLanguage: String
        get() = prefs.getString(KEY_APP_LANGUAGE, LANGUAGE_ENGLISH) ?: LANGUAGE_ENGLISH
        set(value) = prefs.edit().putString(KEY_APP_LANGUAGE, value).apply()

    var quizDirection: String
        get() = when (prefs.getString(KEY_QUIZ_DIRECTION, DIRECTION_ENG_TO_DEU)) {
            DIRECTION_ENG_TO_DEU -> DIRECTION_ENG_TO_DEU
            DIRECTION_ARA_TO_DEU -> DIRECTION_ARA_TO_DEU
            DIRECTION_ARA_TO_ENG -> DIRECTION_ARA_TO_ENG
            // Older builds offered German-to-English; keep those installs usable
            // by moving them to the closest supported English-practice direction.
            DIRECTION_DEU_TO_ENG -> DIRECTION_ARA_TO_ENG
            else -> DIRECTION_ENG_TO_DEU
        }
        set(value) = prefs.edit().putString(KEY_QUIZ_DIRECTION, value).apply()

    var onboardingComplete: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, value).apply()

    var subjectsConfigured: Boolean
        get() = prefs.getBoolean(KEY_SUBJECTS_CONFIGURED, false)
        set(value) = prefs.edit().putBoolean(KEY_SUBJECTS_CONFIGURED, value).apply()

    var permissionsSetupComplete: Boolean
        get() = prefs.getBoolean(KEY_PERMISSIONS_SETUP_COMPLETE, false)
        set(value) = prefs.edit().putBoolean(KEY_PERMISSIONS_SETUP_COMPLETE, value).apply()

    /** Last app version whose release notes the user has seen. */
    var lastSeenVersionCode: Int
        get() = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
        set(value) = prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, value).apply()

    var darkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var liquidGlassTheme: Boolean
        get() = prefs.getBoolean(KEY_LIQUID_GLASS_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_LIQUID_GLASS_THEME, value).apply()

    var liquidGlassAmoled: Boolean
        get() = prefs.getBoolean(KEY_LIQUID_GLASS_AMOLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LIQUID_GLASS_AMOLED, value).apply()

    var liquidGlassBackgroundEnabled: Boolean
        get() = prefs.getBoolean(KEY_LIQUID_GLASS_BACKGROUND_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LIQUID_GLASS_BACKGROUND_ENABLED, value).apply()

    var liquidGlassBackgroundId: String
        get() = prefs.getString(KEY_LIQUID_GLASS_BACKGROUND_ID, "warm") ?: "warm"
        set(value) = prefs.edit().putString(KEY_LIQUID_GLASS_BACKGROUND_ID, value).apply()

    var liquidGlassFrost: Int
        get() = prefs.getInt(KEY_LIQUID_GLASS_FROST, DEFAULT_GLASS_FROST).coerceIn(0, 100)
        set(value) = prefs.edit().putInt(KEY_LIQUID_GLASS_FROST, value.coerceIn(0, 100)).apply()

    var liquidGlassDistortion: Int
        get() = prefs.getInt(KEY_LIQUID_GLASS_DISTORTION, DEFAULT_GLASS_DISTORTION).coerceIn(0, 100)
        set(value) = prefs.edit().putInt(KEY_LIQUID_GLASS_DISTORTION, value.coerceIn(0, 100)).apply()

    companion object {
        private const val KEY_BLOCKED = "blocked_packages"
        private const val KEY_LIMIT_PREFIX = "limit_"
        private const val KEY_SPLITS_PREFIX = "limit_splits_"
        private const val KEY_SPLIT_BREAK_MINUTES = "split_break_minutes"
        private const val KEY_PHASE_COUNTER_PREFIX = "phase_counter_"
        private const val KEY_LIMIT_ALERT_PREFIX = "limit_alert_"
        private const val KEY_LIMIT_ALERT_SENT_PREFIX = "limit_alert_sent_"
        private const val KEY_QUIZ_LEVEL = "quiz_level"
        private const val KEY_ACTIVE_SUBJECT = "active_subject"
        private const val KEY_QUIZ_LANGUAGE = "quiz_language"
        private const val KEY_ENABLED_SUBJECTS = "enabled_subjects"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_QUIZ_DIRECTION = "quiz_direction"
        private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        private const val KEY_SUBJECTS_CONFIGURED = "subjects_configured"
        private const val KEY_PERMISSIONS_SETUP_COMPLETE = "permissions_setup_complete"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_LIQUID_GLASS_THEME = "liquid_glass_theme"
        private const val KEY_LIQUID_GLASS_AMOLED = "liquid_glass_amoled"
        private const val KEY_LIQUID_GLASS_BACKGROUND_ENABLED = "liquid_glass_background_enabled"
        private const val KEY_LIQUID_GLASS_BACKGROUND_ID = "liquid_glass_background_id"
        private const val KEY_LIQUID_GLASS_FROST = "liquid_glass_frost"
        private const val KEY_LIQUID_GLASS_DISTORTION = "liquid_glass_distortion"
        private const val KEY_SLEEP_ENABLED = "sleep_enabled"
        private const val KEY_SLEEP_START = "sleep_start"
        private const val KEY_SLEEP_END = "sleep_end"
        const val DEFAULT_LIMIT_MINUTES = 60
        const val MIN_LIMIT_MINUTES = 0
        const val MAX_LIMIT_MINUTES = 419
        const val LIMIT_STEP_MINUTES = 15
        const val DEFAULT_LIMIT_ALERT_MINUTES = 0
        const val MAX_LIMIT_ALERT_MINUTES = 20
        const val DEFAULT_SPLIT_BREAK_MINUTES = 15
        const val MIN_SPLIT_BREAK_MINUTES = 5
        const val MAX_SPLIT_BREAK_MINUTES = 60
        const val LEVEL_A1 = "A1"
        const val LEVEL_A2 = "A2"
        const val LEVEL_B1 = "B1"
        const val LEVEL_MIX = "MIX"
        const val LANGUAGE_ENGLISH = "en"
        const val LANGUAGE_ARABIC = "ar"
        const val LANGUAGE_FRENCH = "fr"
        const val DIRECTION_ENG_TO_DEU = "ENG_DEU"
        const val DIRECTION_ARA_TO_DEU = "ARA_DEU"
        const val DIRECTION_ARA_TO_ENG = "ARA_ENG"
        /** Legacy value, migrated to [DIRECTION_ARA_TO_ENG] by [quizDirection]. */
        const val DIRECTION_DEU_TO_ENG = "DEU_ENG"
        const val DEFAULT_GLASS_FROST = 12
        const val DEFAULT_GLASS_DISTORTION = 68

        private fun todayKey(): Int = java.util.Calendar.getInstance().let {
            it.get(java.util.Calendar.YEAR) * 1000 + it.get(java.util.Calendar.DAY_OF_YEAR)
        }
    }
}
