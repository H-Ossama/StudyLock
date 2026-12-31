package com.deutschlock.app.ui.updates

data class ReleaseNotesSection(
    val title: String,
    val items: List<String>,
)

object ReleaseNotes {
    val sections = listOf(
        ReleaseNotesSection(
            title = "New",
            items = listOf(
                "Search apps from a compact bottom bar that expands when focused.",
                "Leaving Apps with unconfirmed selections now asks you to confirm or discard them.",
            ),
        ),
        ReleaseNotesSection(
            title = "Fixed",
            items = listOf(
                "Language quizzes keep questions and answers in the practiced language; explanations follow your guidance language.",
                "Arabic guidance no longer flips quiz questions, answers, or word-order chips.",
                "Recent answers in Stats now render with the correct text direction.",
                "The app list no longer shifts when the keyboard opens; Enter or Search closes the keyboard.",
                "Status bar icons stay visible in Liquid Glass AMOLED with dark phone mode.",
            ),
        ),
    )
}
