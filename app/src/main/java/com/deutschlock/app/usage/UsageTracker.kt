package com.deutschlock.app.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import java.util.Calendar

/** Reads per-app foreground time for today through UsageStatsManager. */
object UsageTracker {

    data class UsageWindow(val todayMinutes: Int, val intervalMinutes: Int)

    private const val STATUS_PREFS = "usage_status"
    private const val LAST_USAGE_CHECK = "last_usage_check_at"

    fun markUsageChecked(context: Context, atMillis: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(STATUS_PREFS, Context.MODE_PRIVATE)
            .edit().putLong(LAST_USAGE_CHECK, atMillis).apply()
    }

    fun lastUsageCheckMillis(context: Context): Long =
        context.getSharedPreferences(STATUS_PREFS, Context.MODE_PRIVATE).getLong(LAST_USAGE_CHECK, 0L)

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun usageAccessSettingsIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    /**
     * Foreground minutes for [packageName] since midnight, or 0 when usage
     * access is missing. Reads raw usage events rather than aggregated stats,
     * so a session that is still in progress counts up to right now instead
     * of lagging behind the last aggregation window. The math itself lives
     * in [UsageMath] so it stays unit-testable.
     */
    fun minutesUsedToday(context: Context, packageName: String): Int {
        if (!hasUsageAccess(context)) return 0
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()

        val events = usm.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        val points = mutableListOf<UsageMath.Point>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != packageName) continue
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            ) {
                points.add(UsageMath.Point(event.eventType, event.timeStamp))
            }
        }
        val totalMillis = UsageMath.foregroundMillis(points, startOfDay, now)
        return (totalMillis / 60_000L).toInt()
    }

    /** Reads usage events once for a set of apps, which keeps the home-screen widget responsive. */
    fun minutesUsedToday(context: Context, packageNames: Collection<String>): Map<String, Int> {
        if (packageNames.isEmpty() || !hasUsageAccess(context)) return emptyMap()
        val requested = packageNames.toSet()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        val pointsByPackage = mutableMapOf<String, MutableList<UsageMath.Point>>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val packageName = event.packageName
            if (packageName in requested && (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                        event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)
            ) {
                pointsByPackage.getOrPut(packageName) { mutableListOf() }
                    .add(UsageMath.Point(event.eventType, event.timeStamp))
            }
        }
        return requested.associateWith { packageName ->
            (UsageMath.foregroundMillis(pointsByPackage[packageName].orEmpty(), startOfDay, now) / 60_000L).toInt()
        }
    }

    /** Foreground minutes inside an interval, counted from local midnight. */
    fun minutesUsedBetween(context: Context, packageName: String, startMillis: Long, endMillis: Long): Int {
        if (!hasUsageAccess(context) || endMillis <= startMillis) return 0
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis().coerceAtMost(endMillis)
        val intervalStart = startMillis.coerceAtLeast(startOfDay)
        if (intervalStart >= now) return 0
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usm.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        val points = mutableListOf<UsageMath.Point>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != packageName) continue
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            ) {
                points.add(UsageMath.Point(event.eventType, event.timeStamp))
            }
        }
        return (UsageMath.foregroundMillisBetween(points, intervalStart, now) / 60_000L).toInt()
    }

    /** Reads today's events once when enforcement needs both daily and phase totals. */
    fun usageTodayAndBetween(
        context: Context,
        packageName: String,
        startMillis: Long,
        endMillis: Long,
    ): UsageWindow {
        if (!hasUsageAccess(context)) return UsageWindow(0, 0)
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()
        val intervalEnd = now.coerceAtMost(endMillis)
        val intervalStart = startMillis.coerceAtLeast(startOfDay)
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usm.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        val points = mutableListOf<UsageMath.Point>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName == packageName &&
                (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)
            ) points.add(UsageMath.Point(event.eventType, event.timeStamp))
        }
        val todayMillis = UsageMath.foregroundMillis(points, startOfDay, now)
        val intervalMillis = if (intervalEnd > intervalStart) {
            UsageMath.foregroundMillisBetween(points, intervalStart, intervalEnd)
        } else 0L
        return UsageWindow((todayMillis / 60_000L).toInt(), (intervalMillis / 60_000L).toInt())
    }

    /**
     * Per-day foreground minutes for [packageName] over the last [days] days,
     * keyed by local day ("yyyy-MM-dd"). Uses daily aggregated stats, which
     * Android keeps for about a week, so this is a recent-history view.
     */
    fun dailyMinutes(context: Context, packageName: String, days: Int): Map<String, Int> {
        if (!hasUsageAccess(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val start = end - days * 24 * 60 * 60 * 1000L
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) ?: return emptyMap()
        val result = mutableMapOf<String, Int>()
        val dayFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        for (usage in stats) {
            if (usage.packageName != packageName) continue
            val day = dayFormat.format(java.util.Date(usage.firstTimeStamp))
            val minutes = (usage.totalTimeInForeground / 60_000L).toInt()
            result[day] = (result[day] ?: 0) + minutes
        }
        return result
    }

    /**
     * The app currently in the foreground, replaying the last two minutes of
     * usage events, or null when usage access is missing or nothing was seen.
     * Used by the lock service to recover after a (re)bind, when no fresh
     * accessibility window event is available yet.
     */
    fun currentForegroundApp(context: Context): String? {
        if (!hasUsageAccess(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - 120_000L, now)
        val event = UsageEvents.Event()
        var foreground: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> foreground = event.packageName
                UsageEvents.Event.MOVE_TO_BACKGROUND ->
                    if (event.packageName == foreground) foreground = null
            }
        }
        return foreground
    }
}
