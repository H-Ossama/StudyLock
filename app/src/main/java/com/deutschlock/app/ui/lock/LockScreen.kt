package com.deutschlock.app.ui.lock

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import com.deutschlock.app.ui.locale.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.SurfaceDark
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.RulingLabel
import com.deutschlock.app.ui.theme.VerticalRail
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassAmoled
import com.deutschlock.app.data.QuickPeekLogic
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.data.FrictionLogic
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen lock over a blocked app.
 * Friction, not a cage: failed quizzes rest the button behind a live
 * countdown, quiz tries per hour are limited, and the override to
 * simply go home is always visible and labeled as an override.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun LockScreen(
    lockedPackage: String,
    cooldownSeconds: Long,
    triesLeft: Int,
    sleepMode: Boolean = false,
    sleepEndLabel: String = "",
    splitPause: Boolean = false,
    splitResumeAtMillis: Long = 0L,
    dailyLimitReached: Boolean = false,
    phaseNumber: Int = 1,
    nextPhaseNumber: Int = 2,
    phaseCount: Int = 1,
    previewMode: Boolean = false,
    quickPeekUsesLeft: Int = QuickPeekLogic.MAX_USES_PER_DAY,
    quickPeekCooldownSeconds: Long = 0L,
    subjects: List<String> = emptyList(),
    initialSubject: String = subjects.firstOrNull().orEmpty(),
    onTakeQuiz: (String) -> Unit,
    onQuickPeek: () -> Unit = {},
    onRefreshQuickPeek: () -> Unit = {},
    onResumeApp: () -> Unit = {},
    onGoHome: () -> Unit,
) {
    val appLabel = rememberAppLabel(lockedPackage)
    var selectedSubject by remember(subjects, initialSubject) { mutableStateOf(initialSubject) }
    var remaining by remember { mutableLongStateOf(cooldownSeconds) }
    LaunchedEffect(cooldownSeconds) {
        var r = cooldownSeconds
        while (r > 0) {
            delay(1000)
            r--
            remaining = r
        }
    }
    var quickPeekWait by remember { mutableLongStateOf(quickPeekCooldownSeconds) }
    var splitWait by remember { mutableLongStateOf(0L) }
    var quickPeekPreviewed by remember { mutableStateOf(false) }
    LaunchedEffect(quickPeekCooldownSeconds) {
        var r = quickPeekCooldownSeconds
        quickPeekWait = r
        while (r > 0) {
            delay(1000)
            r--
            quickPeekWait = r
        }
    }
    LaunchedEffect(splitPause, splitResumeAtMillis) {
        var seconds = if (splitPause && splitResumeAtMillis > 0L) {
            ((splitResumeAtMillis - System.currentTimeMillis() + 999L) / 1000L).coerceAtLeast(0L)
        } else 0L
        splitWait = seconds
        while (seconds > 0L) {
            delay(1000L)
            seconds = ((splitResumeAtMillis - System.currentTimeMillis() + 999L) / 1000L).coerceAtLeast(0L)
            splitWait = seconds
        }
    }
    LaunchedEffect(previewMode, sleepMode) {
        if (!previewMode && !sleepMode) {
            while (true) {
                delay(30_000)
                onRefreshQuickPeek()
            }
        }
    }

    val coolingDown = remaining > 0
    val outOfTries = !coolingDown && triesLeft <= 0
    val buttonText = when {
        coolingDown -> "Try again in ${formatCountdown(remaining)}"
        outOfTries -> "No quiz tries left this hour"
        else -> if (selectedSubject == "German") "Take the German quiz" else "Take the $selectedSubject quiz"
    }

    val glass = LocalLiquidGlass.current
    val amoled = LocalLiquidGlassAmoled.current
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(
            when {
                glass -> Color.Transparent
                else -> SurfaceDark
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 760.dp
        val sideInset = if (maxWidth < 380.dp) 16.dp else 24.dp
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (glass) Arrangement.spacedBy(if (compact) 9.dp else 14.dp) else Arrangement.Center,
            modifier = if (glass) {
                Modifier.fillMaxWidth()
                    .heightIn(max = (maxHeight - 32.dp).coerceAtLeast(1.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = sideInset, vertical = if (compact) 20.dp else 28.dp)
            } else Modifier.padding(32.dp),
        ) {
            if (previewMode) {
                RulingLabel("TEST", if (sleepMode) "Quiet hours" else "Daily limit")
                Spacer(Modifier.height(6.dp))
                Text("Preview only · no app limit changed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            } else {
                RulingLabel(
                    if (splitPause) "%02d / %02d".format(phaseNumber, phaseCount) else "01",
                    when { sleepMode -> "Quiet hours"; splitPause -> "Break between phases"; else -> "Daily limit" },
                )
            }
            if (!glass) Spacer(Modifier.height(18.dp))
            Box(Modifier.size(if (compact && glass) 48.dp else 56.dp).clip(RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                val icon = com.deutschlock.app.util.rememberAppIcon(lockedPackage)
                if (icon != null) androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.fillMaxSize())
                else Text(appLabel.take(1), style = MaterialTheme.typography.headlineMedium, color = BrandViolet)
            }
            if (!glass) Spacer(Modifier.height(14.dp))
            Text(
                text = when { sleepMode -> "Sleep mode"; splitPause -> "Take a break"; else -> "Time's up" },
                style = if (glass) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
                color = com.deutschlock.app.ui.theme.OnSurfaceLight,
            )
            Text(appLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            if (!glass) Spacer(Modifier.height(14.dp))
            if (!glass) {
                VerticalRail(Modifier.height(22.dp))
                Spacer(Modifier.height(14.dp))
            }
            Text(
                text = if (sleepMode) {
                    "$appLabel stays locked until $sleepEndLabel.\nNo quizzes now - get some rest."
                } else if (splitPause && !dailyLimitReached) {
                    if (splitWait > 0L) {
                        val nextTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(splitResumeAtMillis))
                        "Phase $phaseNumber is complete. Phase $nextPhaseNumber opens at $nextTime (${formatSplitWait(splitWait)})."
                    } else {
                        "Phase $nextPhaseNumber is ready. Continue when you’re ready."
                    }
                } else {
                    if (selectedSubject == "German") "$appLabel hit its daily limit.\nPass a German quiz for 15 more minutes."
                    else "$appLabel hit its daily limit.\nPass a short $selectedSubject challenge for 15 more minutes."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = OnSurfaceDim,
                textAlign = TextAlign.Center,
                modifier = if (glass) Modifier.padding(horizontal = 2.dp) else Modifier,
            )
            if (!glass) Spacer(Modifier.height(32.dp))
            if (!sleepMode) {
                if (!splitPause) {
                    if (subjects.size > 1) {
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            subjects.forEach { subject ->
                                FilterChip(selected = selectedSubject == subject, onClick = { selectedSubject = subject }, label = { androidx.compose.material3.Text(subject) })
                            }
                        }
                    }
                    Button(
                    onClick = { onTakeQuiz(selectedSubject) },
                    enabled = !coolingDown && !outOfTries,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = if (glass && amoled) Color(0xFF10233D) else if (glass) Color.White else Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        disabledContentColor = OnSurfaceDim,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = if (glass) Modifier.fillMaxWidth() else Modifier,
                    ) {
                        Text(
                            text = buttonText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (!glass) Spacer(Modifier.height(8.dp))
                }
                if (splitPause && !dailyLimitReached && splitWait == 0L) {
                    Button(
                        onClick = onResumeApp,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandViolet, contentColor = androidx.compose.ui.graphics.Color.White),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Continue to $appLabel", modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.titleMedium)
                    }
                    if (!glass) Spacer(Modifier.height(8.dp))
                }
                if (!splitPause) {
                    Text(
                        text = "$triesLeft of ${FrictionLogic.MAX_TRIES_PER_HOUR} quiz tries left this hour",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceDim,
                    )
                    if (!glass) Spacer(Modifier.height(12.dp))
                }
            }
            if (!sleepMode && !splitPause) {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        if (previewMode) quickPeekPreviewed = true else onQuickPeek()
                    },
                    enabled = previewMode || (quickPeekUsesLeft > 0 && quickPeekWait == 0L),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = when {
                            previewMode -> "Quick peek · 5 min"
                            quickPeekUsesLeft <= 0 -> "No quick peeks left today"
                            quickPeekWait > 0 -> "Quick peek in ${formatQuickPeekWait(quickPeekWait)}"
                            else -> "Quick peek · 5 min"
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                if (!glass) Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        previewMode && quickPeekPreviewed -> "Preview only · no peek was used."
                        previewMode -> "2 per day · 2-hour cooldown · preview only"
                        quickPeekUsesLeft <= 0 -> "You’ve used both peeks. More are available tomorrow."
                        quickPeekWait > 0 -> "$quickPeekUsesLeft ${if (quickPeekUsesLeft == 1) "peek" else "peeks"} left today · 2-hour cooldown"
                        else -> "$quickPeekUsesLeft ${if (quickPeekUsesLeft == 1) "peek" else "peeks"} left today · 2-hour cooldown between uses"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceDim,
                    textAlign = TextAlign.Center,
                )
                if (!glass) Spacer(Modifier.height(12.dp))
            }
            TextButton(onClick = onGoHome) {
                Text(
                    text = "Override: go home without unlocking",
                    color = OnSurfaceDim,
                )
            }
        }
    }
}

private fun formatCountdown(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

private fun formatSplitWait(seconds: Long): String {
    val totalMinutes = (seconds + 59L) / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0) "${hours}h ${minutes}m" else "${totalMinutes}m"
}

private fun formatQuickPeekWait(seconds: Long): String {
    val totalMinutes = (seconds + 59) / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${totalMinutes}m"
}

@Composable
private fun rememberAppLabel(packageName: String): String {
    val context = LocalContext.current
    return remember(packageName) {
        try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }
}
