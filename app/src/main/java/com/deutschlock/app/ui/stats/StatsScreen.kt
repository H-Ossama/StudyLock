package com.deutschlock.app.ui.stats

import android.animation.ValueAnimator
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.deutschlock.app.ui.locale.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.deutschlock.app.data.BlockedAppsStore
import com.deutschlock.app.data.QuestionBank
import com.deutschlock.app.data.SchoolQuestionBank
import com.deutschlock.app.data.ProfileSession
import com.deutschlock.app.data.QuizStatsStore
import com.deutschlock.app.stats.StatsLogic
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.liquidGlassMaterial
import com.deutschlock.app.ui.theme.BrandVioletSoft
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.LiquidGlassGroup
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.SurfaceDark
import com.deutschlock.app.ui.theme.SurfaceElevated
import com.deutschlock.app.ui.theme.TimerAmber
import com.deutschlock.app.ui.theme.TimerGreen
import com.deutschlock.app.ui.theme.TimerRed
import com.deutschlock.app.ui.theme.VerticalRail
import com.deutschlock.app.usage.UsageTracker
import com.deutschlock.app.ui.quiz.isRtlContent
import com.deutschlock.app.util.rememberAppIcon
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val HISTORY_DAYS = 7
private const val RECENT_ANSWER_COUNT = 12

private data class AppWeek(
    val packageName: String,
    val label: String,
    val dayMinutes: Map<String, Int>,
    val limit: Int,
)

@Composable
fun StatsScreen(store: BlockedAppsStore, bottomOverlayPadding: Dp = 0.dp) {
    val context = LocalContext.current
    val motionDuration = if (ValueAnimator.areAnimatorsEnabled()) 240 else 0
    val dayKeys = remember {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        (0 until HISTORY_DAYS).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }.time.let(format::format)
        }
    }
    val appsState by produceState<List<AppWeek>?>(null, store.blockedPackages) {
        val packages = store.blockedPackages
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            packages.map { pkg ->
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                } catch (_: PackageManager.NameNotFoundException) {
                    pkg
                }
                AppWeek(pkg, label, UsageTracker.dailyMinutes(context, pkg, HISTORY_DAYS), store.dailyLimitMinutes(pkg))
            }.sortedBy { it.label.lowercase() }
        }
    }
    val apps = appsState.orEmpty()
    val quizStats = remember { QuizStatsStore(context) }
    val answers = remember { quizStats.answerHistory() }
    val germanLearner = "German" in BlockedAppsStore(context).enabledSubjects
    val practiceLabel = if (germanLearner) "Quiz practice" else "Study practice"
    val questionById = remember { (QuestionBank(context).all() + SchoolQuestionBank(context).all()).associateBy { it.id } }
    val answersByDay = remember(answers, dayKeys) { answers.filter { it.date in dayKeys }.groupBy { it.date } }
    val weekAnswers = answers.filter { it.date in dayKeys }
    val weekCorrect = weekAnswers.count { it.correct }
    val weekAccuracy = if (weekAnswers.isEmpty()) null else weekCorrect * 100 / weekAnswers.size
    val dayMinutes = dayKeys.map { day ->
        apps.associate { it.packageName to (it.dayMinutes[day] ?: 0) }
    }
    val limits = apps.associate { it.packageName to it.limit }
    val underLimitByDay = dayMinutes.map { StatsLogic.dayUnderLimit(it, limits) }
    val cleanDays = if (apps.isEmpty()) 0 else underLimitByDay.count { it }
    val streak = if (apps.isEmpty()) 0 else StatsLogic.currentStreak(underLimitByDay)
    val recentAnswers = answers.takeLast(RECENT_ANSWER_COUNT).asReversed()
    var selectedDay by remember { mutableStateOf(dayKeys.first()) }
    var showAllAnswers by remember { mutableStateOf(false) }

    Scaffold(containerColor = if (LocalLiquidGlass.current) androidx.compose.ui.graphics.Color.Transparent else BackgroundDark) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 22.dp),
            contentPadding = PaddingValues(bottom = bottomOverlayPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item {
                val range = remember(dayKeys) {
                    val parse = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val short = SimpleDateFormat("MMM d", Locale.getDefault())
                    "${short.format(parse.parse(dayKeys.last())!!)} – ${short.format(parse.parse(dayKeys.first())!!)}"
                }
                Column(Modifier.padding(top = 18.dp, bottom = 14.dp)) {
                    Text("Stats", style = MaterialTheme.typography.headlineMedium, color = OnSurfaceLight)
                    Text(if (germanLearner) "App use and German progress" else "App use and study progress", style = MaterialTheme.typography.bodyLarge, color = OnSurfaceDim)
                    Text(range, style = MaterialTheme.typography.labelLarge, color = BrandViolet, modifier = Modifier.padding(top = 6.dp))
                }
                Hairline()
                Spacer(Modifier.height(18.dp))
                LiquidGlassGroup {
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        OverviewMetric(if (apps.isEmpty()) "—" else "$cleanDays / $HISTORY_DAYS", if (apps.isEmpty()) "select apps" else "days within limits", Modifier.weight(1f))
                        VerticalRail(Modifier.height(42.dp))
                        OverviewMetric(if (apps.isEmpty()) "—" else "$streak ${if (streak == 1) "day" else "days"}", if (apps.isEmpty()) "add apps to track" else "current streak", Modifier.weight(1f))
                        VerticalRail(Modifier.height(42.dp))
                        OverviewMetric(weekAccuracy?.let { "$it%" } ?: "—", "quiz accuracy", Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(18.dp))
                Hairline()
                Spacer(Modifier.height(22.dp))

                Text("App use", style = MaterialTheme.typography.headlineSmall, color = OnSurfaceLight)
                Text("Select a day to compare each app with its limit.", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                WeekDayPicker(dayKeys, selectedDay, motionDuration) { selectedDay = it }
                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = selectedDay,
                    transitionSpec = {
                        (fadeIn(tween(motionDuration)) + slideInVertically(tween(motionDuration)) { it / 14 }) togetherWith
                            (fadeOut(tween(motionDuration / 2)) + slideOutVertically(tween(motionDuration / 2)) { -it / 14 })
                    },
                    label = "Selected day summary",
                ) { day ->
                    val selectedDate = dateLabel(day, "EEEE, MMM d")
                    val used = apps.sumOf { it.dayMinutes[day] ?: 0 }
                    val allowance = apps.sumOf { it.limit }
                    val reached = apps.count { (it.dayMinutes[day] ?: 0) >= it.limit }
                    val over = apps.count { (it.dayMinutes[day] ?: 0) > it.limit }
                    val stateColor = when {
                        over > 0 -> TimerRed
                        reached > 0 -> TimerAmber
                        else -> TimerGreen
                    }
                    Column(Modifier.fillMaxWidth().liquidGlassMaterial(MaterialTheme.shapes.medium).padding(14.dp)) {
                        Text(selectedDate, style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (apps.isEmpty()) "Select apps to start tracking daily use."
                            else "${StatsLogic.formatMinutes(used)} used across ${apps.size} ${if (apps.size == 1) "app" else "apps"} · ${StatsLogic.formatMinutes(allowance)} combined daily limits",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceLight,
                        )
                        if (apps.isNotEmpty()) {
                            Text(
                                when {
                                    over > 0 -> "$over ${if (over == 1) "app is" else "apps are"} over its limit"
                                    reached > 0 -> "$reached ${if (reached == 1) "app reached" else "apps reached"} its limit"
                                    else -> "All selected apps stayed within their limits"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = stateColor,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                    }
                }
                val selectedAnswers = answersByDay[selectedDay].orEmpty()
                if (selectedAnswers.isNotEmpty()) {
                    Text(
                        "$practiceLabel · ${selectedAnswers.count { it.correct }} right, ${selectedAnswers.count { !it.correct }} to review",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceDim,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (apps.isNotEmpty()) {
                    Text("Selected apps", style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight, modifier = Modifier.padding(top = 16.dp, bottom = 2.dp))
                    Text("Bars show how much of each daily limit was used.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim)
                }
            }
            items(apps, key = { it.packageName }) { app ->
                AppDailyRow(app, selectedDay, motionDuration)
            }

            item {
                Spacer(Modifier.height(24.dp))
                Hairline()
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(practiceLabel, style = MaterialTheme.typography.headlineSmall, color = OnSurfaceLight)
                        Text("Your quiz accuracy this week", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim, modifier = Modifier.padding(top = 4.dp))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(weekAccuracy?.let { "$it%" } ?: "—", style = MaterialTheme.typography.headlineMedium, color = BrandViolet, fontWeight = FontWeight.Bold)
                        Text("ACCURACY", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier.fillMaxWidth()
                        .liquidGlassMaterial(MaterialTheme.shapes.large)
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Last 7 days", style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight, modifier = Modifier.weight(1f))
                        LegendMark(TimerGreen, "Correct")
                        Spacer(Modifier.width(12.dp))
                        LegendMark(TimerRed, "Review")
                    }
                    Spacer(Modifier.height(12.dp))
                    if (weekAnswers.isEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().height(124.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("Your practice will appear here", style = MaterialTheme.typography.titleSmall, color = OnSurfaceLight)
                            Text("Complete a quiz to start your weekly chart.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 4.dp))
                        }
                    } else {
                        AnswerWeekChart(dayKeys, answersByDay, selectedDay, motionDuration) { selectedDay = it }
                        val selectedAnswers = answersByDay[selectedDay].orEmpty()
                        val correct = selectedAnswers.count { it.correct }
                        Spacer(Modifier.height(8.dp))
                        Hairline()
                        Text(
                            if (selectedAnswers.isEmpty()) "No answers on ${dateLabel(selectedDay, "MMM d")}."
                            else "${dateLabel(selectedDay, "EEE, MMM d")}  ·  $correct correct  ·  ${selectedAnswers.size - correct} to review",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceDim,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Hairline()
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recent answers", style = MaterialTheme.typography.headlineSmall, color = OnSurfaceLight)
                        Text("The correct answer is shown for each question.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 3.dp))
                    }
                    Text("${recentAnswers.size}", style = MaterialTheme.typography.labelLarge, color = BrandViolet)
                }
                if (recentAnswers.isEmpty()) {
                    Text("Your questions and answers will appear here after your first practice.", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim, modifier = Modifier.padding(vertical = 16.dp))
                }
            }

            itemsIndexed(recentAnswers.take(3), key = { index, record -> "${record.date}-${record.questionId}-${record.correct}-$index" }) { _, record ->
                val question = questionById[record.questionId]
                AnswerHistoryRow(record.date, record.correct, question?.prompt ?: practiceLabel, question?.correctAnswer().orEmpty())
            }
            if (recentAnswers.size > 3) {
                item {
                    AnimatedVisibility(
                        visible = showAllAnswers,
                        enter = fadeIn(tween(motionDuration)) + slideInVertically(tween(motionDuration)) { it / 8 },
                        exit = fadeOut(tween(motionDuration / 2)) + slideOutVertically(tween(motionDuration / 2)) { -it / 8 },
                    ) {
                        Column {
                            recentAnswers.drop(3).forEach { record ->
                                val question = questionById[record.questionId]
                                AnswerHistoryRow(record.date, record.correct, question?.prompt ?: practiceLabel, question?.correctAnswer().orEmpty())
                            }
                        }
                    }
                    TextButton(onClick = { showAllAnswers = !showAllAnswers }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (showAllAnswers) "Show fewer" else "Show all ${recentAnswers.size} answers", color = BrandViolet)
                    }
                    Text("Usage history reflects the last week retained by Android.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
                }
            } else {
                item {
                    Text("Usage history reflects the last week retained by Android.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceDim, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))
                }
            }
        }
    }
}

@Composable
private fun OverviewMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = OnSurfaceLight, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WeekDayPicker(dayKeys: List<String>, selectedDay: String, motionDuration: Int, onSelected: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        dayKeys.asReversed().forEach { day ->
            val selected = selectedDay == day
            val container by animateColorAsState(
                if (selected) BrandVioletSoft else BackgroundDark,
                animationSpec = tween(motionDuration),
                label = "Day selection color",
            )
            Column(
                Modifier.weight(1f)
                    .heightIn(min = 54.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(container)
                    .clickable(role = Role.Button, onClickLabel = "Show usage for ${dateLabel(day, "EEEE, MMMM d")}") { onSelected(day) }
                    .semantics { contentDescription = "${dateLabel(day, "EEEE, MMMM d")}${if (selected) ", selected" else ""}" }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(if (day == dayKeys.first()) "Today" else dateLabel(day, "EE"), style = MaterialTheme.typography.labelSmall, color = if (selected) BrandViolet else OnSurfaceDim, maxLines = 1)
                Text(dateLabel(day, "d"), style = MaterialTheme.typography.titleSmall, color = if (selected) BrandViolet else OnSurfaceLight)
                Spacer(Modifier.height(2.dp))
                Box(Modifier.width(18.dp).height(2.dp).clip(CircleShape).background(if (selected) BrandViolet else SurfaceElevated))
            }
        }
    }
}

@Composable
private fun AppDailyRow(app: AppWeek, selectedDay: String, motionDuration: Int) {
    val minutes = app.dayMinutes[selectedDay] ?: 0
    val fraction by animateFloatAsState(
        targetValue = (minutes.toFloat() / app.limit.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(motionDuration),
        label = "${app.label} limit progress",
    )
    val over = minutes > app.limit
    val atLimit = minutes == app.limit
    val status = when {
        minutes == 0 -> "No use"
        over -> "Over by ${StatsLogic.formatMinutes(minutes - app.limit)}"
        atLimit -> "At daily limit"
        else -> "${StatsLogic.formatMinutes(app.limit - minutes)} left"
    }
    val statusColor = when {
        over -> TimerRed
        atLimit -> TimerAmber
        else -> OnSurfaceDim
    }

    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 52.dp)) {
            val icon = rememberAppIcon(app.packageName)
            if (icon != null) Image(icon, contentDescription = "${app.label} icon", contentScale = ContentScale.Fit, modifier = Modifier.size(36.dp).clip(MaterialTheme.shapes.small))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleSmall, color = OnSurfaceLight, maxLines = 2)
                Text(status, style = MaterialTheme.typography.bodySmall, color = statusColor)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(StatsLogic.formatMinutes(minutes), style = MaterialTheme.typography.titleMedium, color = if (over) TimerRed else OnSurfaceLight, fontWeight = FontWeight.SemiBold)
                Text("of ${StatsLogic.formatMinutes(app.limit)}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
            }
        }
        Spacer(Modifier.height(7.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(SurfaceElevated)) {
            if (fraction > 0f) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(if (over || atLimit) TimerRed else BrandViolet, CircleShape))
            }
        }
        Spacer(Modifier.height(8.dp))
        Hairline()
    }
}

@Composable
private fun LegendMark(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
    }
}

@Composable
private fun AnswerWeekChart(
    dayKeys: List<String>,
    answersByDay: Map<String, List<QuizStatsStore.AnswerRecord>>,
    selectedDay: String,
    motionDuration: Int,
    onDaySelected: (String) -> Unit,
) {
    val maxCount = dayKeys.maxOfOrNull { answersByDay[it].orEmpty().size }?.coerceAtLeast(1) ?: 1
    Row(Modifier.fillMaxWidth().height(124.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
        dayKeys.asReversed().forEach { day ->
            val records = answersByDay[day].orEmpty()
            val total = records.size
            val correct = records.count { it.correct }
            val missed = total - correct
            val correctHeight by animateDpAsState((54f * correct / maxCount).dp, tween(motionDuration), label = "Correct answers for ${dateLabel(day, "EE")}")
            val missedHeight by animateDpAsState((54f * missed / maxCount).dp, tween(motionDuration), label = "Answers to review for ${dateLabel(day, "EE")}")
            val selected = selectedDay == day

            Column(
                Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClickLabel = "Show quiz results for ${dateLabel(day, "EEEE, MMMM d")}") { onDaySelected(day) }
                    .semantics { contentDescription = "${dateLabel(day, "EEEE, MMMM d")}: $correct correct, $missed to review${if (selected) ", selected" else ""}" }
                    .padding(horizontal = 2.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(if (total == 0) "—" else "$correct/$total", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Column(Modifier.height(54.dp).fillMaxWidth(0.6f), verticalArrangement = Arrangement.Bottom) {
                    if (missedHeight > 0.dp) Box(Modifier.fillMaxWidth().height(missedHeight).clip(MaterialTheme.shapes.extraSmall).background(TimerRed))
                    if (correctHeight > 0.dp) Box(Modifier.fillMaxWidth().height(correctHeight).clip(MaterialTheme.shapes.extraSmall).background(TimerGreen))
                    if (total == 0) Box(Modifier.fillMaxWidth().height(2.dp).background(SurfaceElevated))
                }
                Spacer(Modifier.height(4.dp))
                Text(if (day == dayKeys.first()) "Today" else dateLabel(day, "EE"), style = MaterialTheme.typography.labelSmall, color = if (selected) BrandViolet else OnSurfaceDim, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AnswerHistoryRow(date: String, correct: Boolean, prompt: String, answer: String) {
    val promptDirection = if (isRtlContent(prompt)) LayoutDirection.Rtl else LayoutDirection.Ltr
    val answerDirection = if (isRtlContent(answer)) LayoutDirection.Rtl else LayoutDirection.Ltr
    Column(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (correct) "Correct" else "Review", style = MaterialTheme.typography.labelMedium, color = if (correct) TimerGreen else TimerRed, modifier = Modifier.weight(1f))
            Text(dateLabel(date, "MMM d"), style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
        }
        CompositionLocalProvider(LocalLayoutDirection provides promptDirection) {
            Text(
                prompt,
                style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                color = OnSurfaceLight,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        if (answer.isNotBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides answerDirection) {
                Text(
                    "Answer: $answer",
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    color = OnSurfaceDim,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Hairline()
    }
}

private fun com.deutschlock.app.data.Question.correctAnswer(): String =
    if (answerWords.isNotEmpty()) answerWords.joinToString(" ") else options.getOrNull(answerIndex).orEmpty()

private fun dateLabel(day: String, pattern: String): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day)!!)
