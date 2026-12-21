package com.deutschlock.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.ui.locale.Text
import com.deutschlock.app.ui.theme.LiquidGlassBackdrop
import com.deutschlock.app.ui.theme.LiquidGlassSurface
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassAmoled

private data class WelcomePage(val title: String, val body: String, val icon: ImageVector)

@Composable
fun WelcomeScreen(
    step: Int,
    language: String,
    darkTheme: Boolean,
    liquidGlass: Boolean,
    direction: String,
    onLanguage: (String) -> Unit,
    onTheme: (dark: Boolean, glass: Boolean) -> Unit,
    onDirection: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val darkCanvas = if (glass) LocalLiquidGlassAmoled.current else darkTheme
    val background = MaterialTheme.colorScheme.background
    val foreground = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val page = when (step) {
        0 -> WelcomePage(
            "Welcome to StudyLock",
            "Build a calmer screen-time routine, one small choice at a time.",
            Icons.Rounded.AutoAwesome,
        )
        1 -> WelcomePage(
            "Pick a look that feels comfortable.",
            "Choose how StudyLock looks. You can change this any time in Settings.",
            Icons.Rounded.Palette,
        )
        else -> WelcomePage(
            "Choose the direction for your short language quizzes.",
            "Practice English words or German words. You can switch direction later.",
            Icons.Rounded.Translate,
        )
    }

    Scaffold(containerColor = background) { insets ->
        Box(Modifier.fillMaxSize().background(background)) {
            if (glass) LiquidGlassBackdrop(Modifier.fillMaxSize(), dark = darkCanvas)
            Column(
                Modifier.fillMaxSize().padding(insets).padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    StepProgress(step = step, accent = accent)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onSkip) { Text("Skip", color = secondary, fontWeight = FontWeight.Medium) }
                }

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        (fadeIn() + slideInHorizontally { it / 16 }) togetherWith
                            (fadeOut() + slideOutHorizontally { -it / 20 })
                    },
                    label = "Welcome step",
                ) { targetStep ->
                    val contentPage = when (targetStep) {
                        0 -> page.copy(
                            title = "Welcome to StudyLock",
                            body = "Build a calmer screen-time routine, one small choice at a time.",
                            icon = Icons.Rounded.AutoAwesome,
                        )
                        1 -> WelcomePage(
                            "Pick a look that feels comfortable.",
                            "Choose how StudyLock looks. You can change this any time in Settings.",
                            Icons.Rounded.Palette,
                        )
                        else -> WelcomePage(
                            "Choose the direction for your short language quizzes.",
                            "Practice English words or German words. You can switch direction later.",
                            Icons.Rounded.Translate,
                        )
                    }
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 18.dp, bottom = 18.dp),
                    ) {
                        Box(
                            Modifier.size(68.dp).clip(RoundedCornerShape(22.dp))
                                .background(accent.copy(alpha = if (darkCanvas) 0.18f else 0.10f))
                                .then(if (glass) Modifier.border(1.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(22.dp)) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(contentPage.icon, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.height(24.dp))
                        Text(
                            contentPage.title,
                            color = foreground,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(contentPage.body, color = secondary, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(30.dp))

                        when (targetStep) {
                            0 -> {
                                ChoiceLabel("Choose the app language.")
                                Spacer(Modifier.height(10.dp))
                                LanguageChoices(
                                    language = language,
                                    accent = accent,
                                    glass = glass,
                                    dark = darkCanvas,
                                    onSelect = onLanguage,
                                )
                            }
                            1 -> {
                                ChoiceLabel("Theme")
                                Spacer(Modifier.height(10.dp))
                                ThemeChoices(
                                    darkTheme = darkTheme,
                                    liquidGlass = liquidGlass,
                                    accent = accent,
                                    glass = glass,
                                    dark = darkCanvas,
                                    onTheme = onTheme,
                                )
                            }
                            else -> {
                                ChoiceLabel("Quiz direction")
                                Spacer(Modifier.height(10.dp))
                                DirectionChoices(
                                    direction = direction,
                                    accent = accent,
                                    glass = glass,
                                    dark = darkCanvas,
                                    onSelect = onDirection,
                                )
                            }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        TextButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Back", fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    FilledIconButton(
                        onClick = onContinue,
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            if (step == 2) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = if (step == 2) "Finish setup" else "Next",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepProgress(step: Int, accent: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { index ->
            val width by animateDpAsState(
                targetValue = if (index == step) 24.dp else 7.dp,
                animationSpec = spring(stiffness = 500f),
                label = "Welcome progress $index",
            )
            Box(
                Modifier.width(width).height(6.dp).clip(CircleShape)
                    .background(if (index <= step) accent else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
private fun ChoiceLabel(label: String) {
    Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun LanguageChoices(language: String, accent: Color, glass: Boolean, dark: Boolean, onSelect: (String) -> Unit) {
    ChoiceGroup(glass, dark, RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            LanguageChoice("English", "EN", language == BlockedAppsStore.LANGUAGE_ENGLISH, accent, Modifier.weight(1f)) {
                onSelect(BlockedAppsStore.LANGUAGE_ENGLISH)
            }
            LanguageChoice("العربية", "ع", language == BlockedAppsStore.LANGUAGE_ARABIC, accent, Modifier.weight(1f)) {
                onSelect(BlockedAppsStore.LANGUAGE_ARABIC)
            }
        }
    }
}

@Composable
private fun LanguageChoice(label: String, code: String, selected: Boolean, accent: Color, modifier: Modifier, onSelect: () -> Unit) {
    Box(
        modifier.heightIn(min = 58.dp).clip(RoundedCornerShape(15.dp))
            .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(code, color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ThemeChoices(
    darkTheme: Boolean,
    liquidGlass: Boolean,
    accent: Color,
    glass: Boolean,
    dark: Boolean,
    onTheme: (Boolean, Boolean) -> Unit,
) {
    ChoiceGroup(glass, dark, RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            ThemeChoice("Light", Icons.Rounded.LightMode, !liquidGlass && !darkTheme, accent, Modifier.weight(1f)) { onTheme(false, false) }
            ThemeChoice("Dark", Icons.Rounded.DarkMode, !liquidGlass && darkTheme, accent, Modifier.weight(1f)) { onTheme(true, false) }
            ThemeChoice("Glass", Icons.Rounded.AutoAwesome, liquidGlass, accent, Modifier.weight(1f)) { onTheme(darkTheme, true) }
        }
    }
}

@Composable
private fun ThemeChoice(label: String, icon: ImageVector, selected: Boolean, accent: Color, modifier: Modifier, onSelect: () -> Unit) {
    Box(
        modifier.heightIn(min = 76.dp).clip(RoundedCornerShape(15.dp))
            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .then(if (selected) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp)) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
private fun DirectionChoices(direction: String, accent: Color, glass: Boolean, dark: Boolean, onSelect: (String) -> Unit) {
    ChoiceGroup(glass, dark, RoundedCornerShape(20.dp)) {
        Column {
            DirectionChoice(
                label = "Practice English with Arabic",
                detail = "Choose the English meaning of an Arabic word.",
                icon = Icons.Rounded.Translate,
                selected = direction == BlockedAppsStore.DIRECTION_ARA_TO_ENG,
                accent = accent,
                onClick = { onSelect(BlockedAppsStore.DIRECTION_ARA_TO_ENG) },
            )
            Box(Modifier.fillMaxWidth().padding(start = 58.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            DirectionChoice(
                label = "Practice German with English",
                detail = "Practice German words from English prompts.",
                icon = Icons.Rounded.Translate,
                selected = direction == BlockedAppsStore.DIRECTION_ENG_TO_DEU,
                accent = accent,
                onClick = { onSelect(BlockedAppsStore.DIRECTION_ENG_TO_DEU) },
            )
            Box(Modifier.fillMaxWidth().padding(start = 58.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            DirectionChoice(
                label = "Practice German with Arabic",
                detail = "Practice German words from Arabic prompts.",
                icon = Icons.Rounded.Language,
                selected = direction == BlockedAppsStore.DIRECTION_ARA_TO_DEU,
                accent = accent,
                onClick = { onSelect(BlockedAppsStore.DIRECTION_ARA_TO_DEU) },
            )
        }
    }
}

@Composable
private fun DirectionChoice(label: String, detail: String, icon: ImageVector, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 76.dp).selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
        }
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ChoiceGroup(glass: Boolean, dark: Boolean, shape: RoundedCornerShape, content: @Composable () -> Unit) {
    if (glass) {
        LiquidGlassSurface(Modifier.fillMaxWidth(), shape, dark, content)
    } else {
        Box(
            Modifier.fillMaxWidth().clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        ) { content() }
    }
}
