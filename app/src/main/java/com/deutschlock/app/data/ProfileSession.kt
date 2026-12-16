package com.deutschlock.app.data

import android.content.Context

/** Shared local learner settings. There is no account or profile selection in this offline app. */
object ProfileSession {
    fun active(context: Context): List<String> = availableSubjects(context)
    fun availableSubjects(context: Context): List<String> = listOf("German") + SchoolQuestionBank(context).all().map { it.subject }.distinct().sorted()
    fun preferencesName(context: Context, base: String): String = base
    fun imageUri(context: Context): String? = null
    fun setImageUri(context: Context, uri: String?) = Unit
}
