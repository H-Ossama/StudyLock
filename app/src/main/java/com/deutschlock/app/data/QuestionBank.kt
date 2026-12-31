package com.deutschlock.app.data

import android.content.Context
import org.json.JSONObject

data class Question(
    val id: Int,
    val type: String,
    val level: String,
    val difficulty: Int,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val answerWords: List<String>,
    val subject: String = "German",
    val explanation: String = "",
    val promptArabic: String = "",
    val promptFrench: String = "",
    val optionsArabic: List<String> = emptyList(),
    val optionsFrench: List<String> = emptyList(),
    val explanationArabic: String = "",
    val explanationFrench: String = "",
    val answerWordsArabic: List<String> = emptyList(),
    val answerWordsFrench: List<String> = emptyList(),
) {
    fun localized(language: String): Question {
        if (language != "ar" && language != "fr") return this
        val translatedExplanation = if (language == "ar") explanationArabic else explanationFrench
        // Language practice must always keep its questions, answer options, and
        // sentence chips in the language being practiced. Only the study note
        // (explanation) follows the chosen guidance language. Translating the
        // exercise itself into Arabic/French turns it into a translation task
        // with a meaningless answer key, and previously broke every question
        // not explicitly tagged as a fill-in blank. This applies to English and
        // French practice too; only non-language school subjects are localized.
        if (subject.lowercase() in LANGUAGE_SUBJECTS) {
            return copy(explanation = translatedExplanation.ifBlank { explanation })
        }
        return when (language) {
            "ar" -> copy(
                prompt = promptArabic.ifBlank { prompt },
                options = optionsArabic.takeIf { it.size == options.size } ?: options,
                explanation = translatedExplanation.ifBlank { explanation },
                answerWords = answerWordsArabic.takeIf { it.size == answerWords.size } ?: answerWords,
            )
            else -> copy(
                prompt = promptFrench.ifBlank { prompt },
                options = optionsFrench.takeIf { it.size == options.size } ?: options,
                explanation = translatedExplanation.ifBlank { explanation },
                answerWords = answerWordsFrench.takeIf { it.size == answerWords.size } ?: answerWords,
            )
        }
    }
    companion object {
        private val LANGUAGE_SUBJECTS = setOf("german", "english", "french")
        const val TYPE_CHOICE = "choice"
        const val TYPE_BLANK = "blank"
        const val TYPE_ORDER = "order"
    }
}

/**
 * Loads the bundled A1/A2/B1 question bank from assets. Round building
 * (level filter, recency exclusion, difficulty spread, shuffling, spaced
 * repetition) lives in [QuizLogic] so it stays unit-testable.
 */
class QuestionBank(private val context: Context) {

    fun all(): List<Question> {
        val text = context.assets.open("quiz_questions.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val array = root.getJSONArray("questions")
        val all = mutableListOf<Question>()
        for (i in 0 until array.length()) {
            val q = array.getJSONObject(i)
            val options = q.optJSONArray("options")
            val words = q.optJSONArray("words")
            all.add(
                Question(
                    id = q.getInt("id"),
                    type = q.optString("type", Question.TYPE_CHOICE),
                    level = q.optString("level", "A1"),
                    difficulty = q.optInt("d", 2),
                    prompt = q.getString("prompt"),
                    options = options?.let { o -> List(o.length()) { o.getString(it) } } ?: emptyList(),
                    answerIndex = q.optInt("answer", -1),
                    answerWords = words?.let { w -> List(w.length()) { w.getString(it) } } ?: emptyList(),
                    subject = q.optString("subject", "German"),
                    explanation = q.optString("explanation", "").ifBlank { GermanExplanationBank.get(q.getInt("id"), "en").orEmpty() },
                    promptArabic = q.optString("prompt_ar", ""), promptFrench = q.optString("prompt_fr", ""),
                    optionsArabic = q.optJSONArray("options_ar")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
                    optionsFrench = q.optJSONArray("options_fr")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
                    explanationArabic = q.optString("explanation_ar", "").ifBlank { GermanExplanationBank.get(q.getInt("id"), "ar").orEmpty() },
                    explanationFrench = q.optString("explanation_fr", "").ifBlank { GermanExplanationBank.get(q.getInt("id"), "fr").orEmpty() },
                    answerWordsArabic = q.optJSONArray("words_ar")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
                    answerWordsFrench = q.optJSONArray("words_fr")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
                ),
            )
        }
        // Never present a question the user cannot answer (missing options,
        // bad answer index, too few order words). One malformed bank entry
        // must not dead-end a quiz round.
        return all.filter(QuizLogic::isAnswerable)
    }

    fun draw(
        count: Int = QUESTIONS_PER_ROUND,
        level: String? = null,
        recentIds: Set<Int> = emptySet(),
        dueWrongIds: List<Int> = emptyList(),
        direction: String? = null,
        targetDifficulty: Int? = null,
    ): List<Question> = if (
        !level.equals(BlockedAppsStore.LEVEL_B1, ignoreCase = true) && (
            direction == BlockedAppsStore.DIRECTION_DEU_TO_ENG ||
                direction == BlockedAppsStore.DIRECTION_ENG_TO_DEU ||
                direction == BlockedAppsStore.DIRECTION_ARA_TO_DEU ||
                direction == BlockedAppsStore.DIRECTION_ARA_TO_ENG
            )
    ) {
        drawBilingual(count, direction, recentIds, dueWrongIds)
    } else {
        QuizLogic.drawRound(
            all().let { questions ->
                if (targetDifficulty == null) questions else questions.filter { it.difficulty <= targetDifficulty + 1 }
                    .ifEmpty { questions }
            }, count, level, recentIds, dueWrongIds,
        )
    }

    /** A vocabulary pool that can be asked in either English/German direction. */
    private fun drawBilingual(count: Int, direction: String, recentIds: Set<Int>, dueWrongIds: List<Int>): List<Question> {
        val toGerman = direction == BlockedAppsStore.DIRECTION_ENG_TO_DEU || direction == BlockedAppsStore.DIRECTION_ARA_TO_DEU
        val sourceArabic = direction == BlockedAppsStore.DIRECTION_ARA_TO_DEU || direction == BlockedAppsStore.DIRECTION_ARA_TO_ENG
        val baseId = when (direction) {
            BlockedAppsStore.DIRECTION_ENG_TO_DEU -> 2_000
            BlockedAppsStore.DIRECTION_DEU_TO_ENG -> 3_000 // Legacy direction IDs
            BlockedAppsStore.DIRECTION_ARA_TO_DEU -> 4_000
            else -> 5_000
        }
        val due = words.filterIndexed { index, _ -> baseId + index in dueWrongIds }.shuffled().take(QuizLogic.MAX_SRS_PER_ROUND)
        val dueIds = due.map { words.indexOf(it) }.toSet()
        var freshIndices = words.indices.filter { baseId + it !in recentIds && it !in dueIds }
        if (freshIndices.size < count - due.size) freshIndices = words.indices.filter { it !in dueIds }
        val picked = (due + freshIndices.shuffled().take((count - due.size).coerceAtLeast(0)).map(words::get)).shuffled()
        return picked.map { pair ->
            val correct = when {
                toGerman -> pair.german
                else -> pair.english
            }
            val source = when {
                sourceArabic -> pair.arabic
                toGerman -> pair.english
                else -> pair.german
            }
            val distractors = words.asSequence()
                .filter { it != pair }
                .map { if (toGerman) it.german else it.english }
                .distinct()
                .shuffled()
                .take(3)
                .toList()
            val options = (listOf(correct) + distractors).shuffled()
            Question(
                id = baseId + words.indexOf(pair),
                type = Question.TYPE_CHOICE,
                level = "A1",
                difficulty = 1,
                prompt = when {
                    sourceArabic && toGerman -> "اختر الكلمة الألمانية المقابلة لـ «$source»."
                    sourceArabic -> "ما معنى «$source» بالإنجليزية؟"
                    toGerman -> "Choose the German word for “$source”."
                    else -> "What does “$source” mean in English?"
                },
                options = options,
                answerIndex = options.indexOf(correct),
                answerWords = emptyList(),
                subject = "German",
            )
        }
    }

    companion object {
        const val QUESTIONS_PER_ROUND = 5
        const val PASSING_SCORE = 4

        private data class WordPair(val english: String, val german: String, val arabic: String)
        private val words = listOf(
            WordPair("hello", "Hallo", "مرحبًا"), WordPair("goodbye", "Auf Wiedersehen", "مع السلامة"), WordPair("please", "bitte", "من فضلك"),
            WordPair("thank you", "danke", "شكرًا"), WordPair("yes", "ja", "نعم"), WordPair("no", "nein", "لا"),
            WordPair("good morning", "Guten Morgen", "صباح الخير"), WordPair("good evening", "Guten Abend", "مساء الخير"),
            WordPair("water", "das Wasser", "ماء"), WordPair("bread", "das Brot", "خبز"), WordPair("apple", "der Apfel", "تفاحة"),
            WordPair("book", "das Buch", "كتاب"), WordPair("house", "das Haus", "منزل"), WordPair("school", "die Schule", "مدرسة"),
            WordPair("friend", "der Freund", "صديق"), WordPair("family", "die Familie", "عائلة"), WordPair("child", "das Kind", "طفل"),
            WordPair("city", "die Stadt", "مدينة"), WordPair("time", "die Zeit", "وقت"), WordPair("day", "der Tag", "يوم"),
            WordPair("night", "die Nacht", "ليل"), WordPair("today", "heute", "اليوم"), WordPair("tomorrow", "morgen", "غدًا"),
            WordPair("to eat", "essen", "يأكل"), WordPair("to drink", "trinken", "يشرب"), WordPair("to learn", "lernen", "يتعلم"),
            WordPair("to speak", "sprechen", "يتحدث"), WordPair("to go", "gehen", "يذهب"), WordPair("to come", "kommen", "يأتي"),
            WordPair("to read", "lesen", "يقرأ"), WordPair("to write", "schreiben", "يكتب"), WordPair("big", "groß", "كبير"),
            WordPair("small", "klein", "صغير"), WordPair("new", "neu", "جديد"), WordPair("old", "alt", "قديم"),
            WordPair("good", "gut", "جيد"), WordPair("beautiful", "schön", "جميل"), WordPair("fast", "schnell", "سريع"),
            WordPair("happy", "glücklich", "سعيد"), WordPair("important", "wichtig", "مهم"), WordPair("where", "wo", "أين"),
            WordPair("when", "wann", "متى"), WordPair("who", "wer", "من"), WordPair("what", "was", "ماذا"),
        )
    }
}
