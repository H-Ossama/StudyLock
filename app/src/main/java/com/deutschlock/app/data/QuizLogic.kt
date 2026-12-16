package com.deutschlock.app.data

import kotlin.random.Random

/**
 * Pure quiz-round logic: level filtering, anti-predictability (recent-question
 * exclusion, option shuffling), difficulty spread, and spaced-repetition
 * injection. Kept free of Android so unit tests can pin it all down.
 */
object QuizLogic {

    const val RECENT_WINDOW = 40
    const val MAX_SRS_PER_ROUND = 2

    fun passed(score: Int, total: Int = QuestionBank.QUESTIONS_PER_ROUND): Boolean = score >= kotlin.math.ceil(total * 0.8).toInt()

    fun filterLevel(all: List<Question>, level: String?, count: Int): List<Question> {
        if (level.isNullOrBlank() || level.equals(BlockedAppsStore.LEVEL_MIX, ignoreCase = true)) return all
        val filtered = all.filter { it.level.equals(level, ignoreCase = true) }
        return if (filtered.size >= count) filtered else all
    }

    /**
     * Builds one round: up to [MAX_SRS_PER_ROUND] questions the user got
     * wrong before come back first, the rest are drawn fresh, excluding
     * recently asked questions whenever the pool allows it. Options are
     * shuffled so answers never sit in a predictable spot.
     */
    fun drawRound(
        all: List<Question>,
        count: Int,
        level: String?,
        recentIds: Set<Int>,
        dueWrongIds: List<Int>,
        random: Random = Random.Default,
    ): List<Question> {
        val pool = filterLevel(all, level, count)
        val dueSet = dueWrongIds.toSet()
        val due = pool.filter { it.id in dueSet }.shuffled(random).take(MAX_SRS_PER_ROUND)
        val dueIds = due.map { it.id }.toSet()
        val slots = count - due.size
        var fresh = pool.filter { it.id !in recentIds && it.id !in dueIds }
        if (fresh.size < slots) {
            fresh = pool.filter { it.id !in dueIds }
        }
        val pickedFresh = pickSpread(fresh, slots, random)
        return (due + pickedFresh).shuffled(random).map { shuffledQuestion(it, random) }
    }

    /** Round-robins across difficulty buckets so a round mixes easy and hard. */
    fun pickSpread(pool: List<Question>, count: Int, random: Random = Random.Default): List<Question> {
        if (pool.size <= count) return pool.shuffled(random)
        val buckets = pool.groupBy { it.difficulty }.toSortedMap().values
            .map { it.shuffled(random).toMutableList() }
        val result = mutableListOf<Question>()
        var i = 0
        while (result.size < count && buckets.any { it.isNotEmpty() }) {
            val bucket = buckets[i % buckets.size]
            if (bucket.isNotEmpty()) result.add(bucket.removeAt(0))
            i++
        }
        return result
    }

    /**
     * A question the user can actually answer: non-blank prompt, and either
     * enough options with a valid answer index, or at least two words to
     * order. Malformed bank entries are dropped instead of dead-ending a quiz.
     */
    fun isAnswerable(q: Question): Boolean {
        if (q.prompt.isBlank()) return false
        return when (q.type) {
            Question.TYPE_ORDER -> q.answerWords.size >= 2
            else -> q.options.size >= 2 && q.answerIndex in q.options.indices
        }
    }

    /** Shuffles what the user sees; the correct answer travels with it. */
    fun shuffledQuestion(q: Question, random: Random = Random.Default): Question {
        return when (q.type) {
            Question.TYPE_ORDER -> {
                // The word pool for order questions lives in answerWords; the
                // bundled JSON has no "options" for them. The shuffled copy in
                // options is what the UI shows as tappable chips.
                var words = q.answerWords.shuffled(random)
                if (words == q.answerWords && words.size > 1) {
                    words = words.drop(1) + words.first()
                }
                q.copy(options = words)
            }
            else -> {
                val order = q.options.indices.shuffled(random)
                q.copy(
                    options = order.map { q.options[it] },
                    answerIndex = order.indexOf(q.answerIndex),
                    optionsArabic = q.optionsArabic.takeIf { it.size == q.options.size }?.let { values -> order.map { values[it] } } ?: q.optionsArabic,
                    optionsFrench = q.optionsFrench.takeIf { it.size == q.options.size }?.let { values -> order.map { values[it] } } ?: q.optionsFrench,
                )
            }
        }
    }
}
