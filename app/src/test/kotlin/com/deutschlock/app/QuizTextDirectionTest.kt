package com.deutschlock.app.ui.quiz

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizTextDirectionTest {

    @Test
    fun `german question content is left to right`() {
        assertFalse(isRtlContent("„___ ich Zeit habe, lerne ich Deutsch.“"))
        assertFalse(isRtlContent("Put the words in order: „I learn German every day.“"))
        assertFalse(isRtlContent("Wann Wenn Als"))
    }

    @Test
    fun `french question content is left to right`() {
        assertFalse(isRtlContent("Choisis le bon article : ___ école est grande."))
    }

    @Test
    fun `arabic prompt and options are right to left`() {
        assertTrue(isRtlContent("اختر الكلمة الألمانية المقابلة لـ «ماء»."))
        assertTrue(isRtlContent("متى إذا عندما"))
    }

    @Test
    fun `leading quotes and blanks do not change direction detection`() {
        assertFalse(isRtlContent("___ Lernen"))
        assertTrue(isRtlContent("\"___ لدي وقت\""))
    }

    @Test
    fun `neutral text defaults to left to right`() {
        assertFalse(isRtlContent(""))
        assertFalse(isRtlContent("123 456"))
    }
}
