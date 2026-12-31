package com.deutschlock.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionLocalizationTest {

    private fun germanChoice(id: Int = 76): Question = Question(
        id = id,
        type = Question.TYPE_CHOICE,
        level = "A2",
        difficulty = 2,
        prompt = "„___ ich Zeit habe, lerne ich Deutsch.“",
        options = listOf("Wann", "Wenn", "Als"),
        answerIndex = 1,
        answerWords = emptyList(),
        subject = "German",
        explanation = "Wenn means if/whenever.",
        promptArabic = "\"___ لدي وقت، أتعلم اللغة الألمانية.“",
        promptFrench = "« ___ j’ai du temps, j’apprends l’allemand. »",
        optionsArabic = listOf("متى", "إذا", "عندما"),
        optionsFrench = listOf("Quand", "Si", "Lorsque"),
        explanationArabic = "تعني wenn «إذا/كلما».",
        explanationFrench = "Wenn signifie « si/chaque fois que ».",
    )

    @Test
    fun `german choice question stays german in arabic mode`() {
        val original = germanChoice()
        val localized = original.localized("ar")

        assertEquals(original.prompt, localized.prompt)
        assertEquals(original.options, localized.options)
        assertEquals(original.answerIndex, localized.answerIndex)
        assertEquals("تعني wenn «إذا/كلما».", localized.explanation)
    }

    @Test
    fun `german choice question stays german in french mode`() {
        val original = germanChoice()
        val localized = original.localized("fr")

        assertEquals(original.prompt, localized.prompt)
        assertEquals(original.options, localized.options)
        assertEquals("Wenn signifie « si/chaque fois que ».", localized.explanation)
    }

    @Test
    fun `german blank and order questions keep their original content`() {
        val blank = Question(
            id = 81,
            type = Question.TYPE_BLANK,
            level = "A1",
            difficulty = 1,
            prompt = "„Ich ___ Student.“",
            options = listOf("bin", "bist", "ist"),
            answerIndex = 0,
            answerWords = emptyList(),
            subject = "German",
            explanation = "Explanation",
            promptArabic = "\"أنا ___ طالب.\"",
            optionsArabic = listOf("أنا", "أنت", "هو"),
            explanationArabic = "شرح",
        )
        val order = Question(
            id = 100,
            type = Question.TYPE_ORDER,
            level = "A2",
            difficulty = 2,
            prompt = "Build the sentence",
            options = listOf("Ich", "lerne", "Deutsch"),
            answerIndex = -1,
            answerWords = listOf("Ich", "lerne", "Deutsch"),
            subject = "German",
            explanation = "Explanation",
            promptArabic = "رتب الكلمات",
            optionsArabic = listOf("أنا", "أتعلم", "الألمانية"),
            answerWordsArabic = listOf("أنا", "أتعلم", "الألمانية"),
            explanationArabic = "شرح",
        )

        for (question in listOf(blank, order)) {
            val localized = question.localized("ar")
            assertEquals(question.prompt, localized.prompt)
            assertEquals(question.options, localized.options)
            assertEquals(question.answerWords, localized.answerWords)
            assertEquals("شرح", localized.explanation)
        }
    }

    @Test
    fun `arabic-to-german generated question keeps its arabic prompt and german options`() {
        val generated = Question(
            id = 4009,
            type = Question.TYPE_CHOICE,
            level = "A1",
            difficulty = 1,
            prompt = "اختر الكلمة الألمانية المقابلة لـ «ماء».",
            options = listOf("das Wasser", "das Brot", "der Apfel"),
            answerIndex = 0,
            answerWords = emptyList(),
            subject = "German",
        )

        val localized = generated.localized("ar")
        assertEquals(generated.prompt, localized.prompt)
        assertEquals(generated.options, localized.options)
    }

    @Test
    fun `english subject keeps its english question and options in arabic mode`() {
        val english = Question(
            id = 10001,
            type = Question.TYPE_CHOICE,
            level = "7",
            difficulty = 1,
            prompt = "Choose the correct past tense: Yesterday, we ___ football after school.",
            options = listOf("play", "played", "plays", "playing"),
            answerIndex = 1,
            answerWords = emptyList(),
            subject = "English",
            explanation = "Regular verbs take -ed.",
            promptArabic = "اختر الزمن الماضي الصحيح: بالأمس، ___ كرة القدم بعد المدرسة.",
            optionsArabic = listOf("لعب", "لعب", "لعب", "لعب"),
            explanationArabic = "الأفعال المنتظمة تأخذ -ed.",
        )

        val localized = english.localized("ar")
        assertEquals(english.prompt, localized.prompt)
        assertEquals(english.options, localized.options)
        assertEquals(english.answerIndex, localized.answerIndex)
        assertEquals("الأفعال المنتظمة تأخذ -ed.", localized.explanation)
    }

    @Test
    fun `french subject keeps its french question and options in arabic mode`() {
        val french = Question(
            id = 30001,
            type = Question.TYPE_CHOICE,
            level = "7",
            difficulty = 1,
            prompt = "Choisis le bon article : ___ école est grande.",
            options = listOf("Le", "L’", "Les", "Un"),
            answerIndex = 1,
            answerWords = emptyList(),
            subject = "French",
            explanation = "École is feminine singular.",
            promptArabic = "اختر المادة الصحيحة: ___ المدرسة كبيرة.",
            optionsArabic = listOf("ال", "لام", "ال", "و"),
            explanationArabic = "École مفرد مؤنث.",
        )

        val localized = french.localized("ar")
        assertEquals(french.prompt, localized.prompt)
        assertEquals(french.options, localized.options)
        assertEquals(french.answerIndex, localized.answerIndex)
        assertEquals("École مفرد مؤنث.", localized.explanation)
    }

    @Test
    fun `school subject questions are still localized for arabic guidance`() {
        val school = Question(
            id = 1,
            type = Question.TYPE_CHOICE,
            level = "1",
            difficulty = 2,
            prompt = "What is 2 + 2?",
            options = listOf("3", "4", "5"),
            answerIndex = 1,
            answerWords = emptyList(),
            subject = "Math",
            explanation = "Add the two numbers.",
            promptArabic = "ما هو 2 + 2؟",
            optionsArabic = listOf("3", "4", "5"),
            explanationArabic = "اجمع الرقمين.",
        )

        val localized = school.localized("ar")
        assertEquals("ما هو 2 + 2؟", localized.prompt)
        assertEquals(listOf("3", "4", "5"), localized.options)
        assertEquals("اجمع الرقمين.", localized.explanation)
    }

    @Test
    fun `localizing after shuffling keeps the correct german answer mapped`() {
        val original = germanChoice()
        val shuffled = QuizLogic.shuffledQuestion(original, kotlin.random.Random(7))
        val localized = shuffled.localized("ar")

        assertEquals(shuffled.options, localized.options)
        assertEquals(original.options[original.answerIndex], localized.options[localized.answerIndex])
    }
}
