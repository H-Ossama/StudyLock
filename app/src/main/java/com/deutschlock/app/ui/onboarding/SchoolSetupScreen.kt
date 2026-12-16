package com.deutschlock.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolSetupScreen(store: BlockedAppsStore, onFinish: () -> Unit) {
    val context = LocalContext.current
    val subjects = ProfileSession.availableSubjects(context)
    var selectedSubjects by remember { mutableStateOf<Set<String>>(emptySet()) }
    var quizLanguage by remember { mutableStateOf(store.quizLanguage) }
    Column(
        Modifier.fillMaxSize().widthIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Text("Choose your quiz subjects", style = MaterialTheme.typography.headlineMedium, color = OnSurfaceLight)
        Text("Select what you want to be tested on. You can change this later in Settings.", style = MaterialTheme.typography.bodyLarge, color = OnSurfaceDim, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(24.dp))
        Text("Subjects", style = MaterialTheme.typography.titleLarge, color = OnSurfaceLight)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
            subjects.forEach { subject ->
                FilterChip(
                    selected = subject in selectedSubjects,
                    onClick = {
                        val next = selectedSubjects.toMutableSet()
                        if (!next.add(subject)) next.remove(subject)
                        selectedSubjects = next
                        store.enabledSubjects = next
                        if (next.isNotEmpty() && store.activeSubject !in next) store.activeSubject = next.first()
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    label = { Text(subject) },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Quiz language", style = MaterialTheme.typography.titleLarge, color = OnSurfaceLight)
        Text("Questions, choices, and explanations use this language when a translation is available.", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("English" to BlockedAppsStore.LANGUAGE_ENGLISH, "العربية" to BlockedAppsStore.LANGUAGE_ARABIC, "Français" to BlockedAppsStore.LANGUAGE_FRENCH).forEachIndexed { index, (label, value) ->
            SegmentedButton(selected = quizLanguage == value, onClick = { quizLanguage = value; store.quizLanguage = value }, shape = SegmentedButtonDefaults.itemShape(index, 3), label = { Text(label) })
            }
        }
        Spacer(Modifier.height(30.dp))
        Button(onClick = { store.subjectsConfigured = true; onFinish() }, modifier = Modifier.fillMaxWidth(), enabled = selectedSubjects.isNotEmpty()) { Text("Continue") }
    }
}
