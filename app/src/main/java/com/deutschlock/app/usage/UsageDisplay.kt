package com.deutschlock.app.usage

/**
 * Pure rules for how the Home dashboard talks about usage, kept free of
 * Android so over-limit wording and ring behavior stay unit-testable.
 * The raw numbers were always right; what confused people was the wording
 * ("-59 min left") and a ring that hid everything past 100%.
 */
object UsageDisplay {

    /** Compact dashboard duration: minutes below an hour, then hours and remaining minutes. */
    fun formatDuration(minutes: Int): String {
        val safeMinutes = minutes.coerceAtLeast(0)
        if (safeMinutes < 60) return "$safeMinutes min"
        val hours = safeMinutes / 60
        val remainder = safeMinutes % 60
        return if (remainder == 0) "${hours}h" else "${hours}h ${remainder}min"
    }

    private fun formatGrantDuration(minutes: Int): String {
        val safeMinutes = minutes.coerceAtLeast(0)
        return if (safeMinutes < 60) "$safeMinutes more min" else "${formatDuration(safeMinutes)} more"
    }

    fun isOver(usedMinutes: Int, limitMinutes: Int): Boolean =
        limitMinutes > 0 && usedMinutes > limitMinutes

    /**
     * Percent of the limit used, NOT capped: 198% communicates "way over"
     * where a capped 100% cannot. The ring sweep itself stays capped.
     */
    fun percentOfLimit(usedMinutes: Int, limitMinutes: Int): Int =
        if (limitMinutes > 0) (usedMinutes * 100) / limitMinutes else 0

    /** Big hero line under "Today". Never a negative "left". */
    fun heroPrimary(totalUsed: Int, totalLimit: Int): String = when {
        totalLimit <= 0 -> "No limits yet"
        totalUsed > totalLimit -> "${formatDuration(totalUsed - totalLimit)} over the limit"
        totalUsed == totalLimit -> "Limit reached"
        else -> "${formatDuration(totalLimit - totalUsed)} left"
    }

    /**
     * Per-app status line: what the state is and what to do next. A passed
     * quiz grants [unlockGrantMinutes] more minutes; while an unlock is
     * active it says so and when it ends.
     */
    fun appStatus(
        usedMinutes: Int,
        limitMinutes: Int,
        unlocked: Boolean,
        unlockMinutesLeft: Int,
        unlockGrantMinutes: Int,
    ): String = when {
        unlocked -> "Unlocked - ${formatDuration(unlockMinutesLeft)} left, then it locks again"
        usedMinutes > limitMinutes ->
            "Over by ${formatDuration(usedMinutes - limitMinutes)} - pass a quiz for ${formatGrantDuration(unlockGrantMinutes)}"
        usedMinutes == limitMinutes ->
            "Limit reached - pass a quiz for ${formatGrantDuration(unlockGrantMinutes)}"
        else -> "${formatDuration(limitMinutes - usedMinutes)} left today"
    }
}
