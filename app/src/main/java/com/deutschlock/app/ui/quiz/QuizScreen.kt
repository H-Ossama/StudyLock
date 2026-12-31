package com.deutschlock.app.ui.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.deutschlock.app.ui.locale.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deutschlock.app.data.Question
import com.deutschlock.app.data.QuestionBank
import com.deutschlock.app.data.QuizLogic
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.SurfaceBorder
import com.deutschlock.app.ui.theme.SurfaceElevated
import com.deutschlock.app.ui.theme.TimerGreen
import com.deutschlock.app.ui.theme.TimerRed
import com.deutschlock.app.ui.theme.Hairline
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.SurfaceDark
import com.deutschlock.app.ui.theme.RulingLabel
import com.deutschlock.app.ui.theme.VerticalRail
import com.deutschlock.app.ui.theme.liquidGlassMaterial
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One question per screen. Multiple-choice questions flash the right answer
 * green and a wrong pick red; word-order questions are built by tapping
 * chips into place and checking the sentence. The quiz moves on by itself.
 */
@Composable
fun QuizScreen(
    questions: List<Question>,
    direction: String = com.deutschlock.app.data.BlockedAppsStore.DIRECTION_ENG_TO_DEU,
    subject: String = "German",
    arabic: Boolean = false,
    french: Boolean = false,
    language: String = "en",
    onPassed: () -> Unit,
    onFailed: () -> Unit,
    onQuestionResult: (Question, Boolean) -> Unit = { _, _ -> },
) {
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var waitingForNext by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun advanceQuestion() {
        waitingForNext = false
        if (index + 1 >= questions.size) finished = true else index++
    }

    fun answered(q: Question, correct: Boolean) {
        if (correct) score++
        onQuestionResult(q, correct)
        if (!correct) waitingForNext = true
        else scope.launch { delay(1200); advanceQuestion() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (LocalLiquidGlass.current) Color.Transparent else BackgroundDark),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (finished) {
            val passed = QuizLogic.passed(score, questions.size)
            QuizResult(
                passed = passed,
                score = score,
                total = questions.size,
                arabic = arabic,
                onDone = { if (passed) onPassed() else onFailed() },
            )
        } else {
            val q = questions[index].localized(language)
            // Scrollable: long prompts, wrapped word chips and large font
            // sizes must never push the answer or the Check button off screen.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val directionLabel = when (direction) {
                    com.deutschlock.app.data.BlockedAppsStore.DIRECTION_ARA_TO_DEU -> "AR → DE"
                    com.deutschlock.app.data.BlockedAppsStore.DIRECTION_ARA_TO_ENG -> "AR → EN"
                    com.deutschlock.app.data.BlockedAppsStore.DIRECTION_DEU_TO_ENG -> "DE → EN"
                    else -> "EN → DE"
                }
                RulingLabel(if (arabic) subjectArabic(subject) else if (subject == "German") directionLabel else subject, when { arabic -> "تدريب · ${subjectArabic(subject)}"; french -> "Entraînement · ${subjectFrench(subject)}"; subject == "German" -> "German practice · B1 included"; else -> "$subject practice" })
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (arabic) "السؤال ${index + 1} من ${questions.size}" else if (french) "Question ${index + 1} sur ${questions.size}" else "Question ${index + 1} of ${questions.size}", style = MaterialTheme.typography.titleLarge, color = OnSurfaceLight, modifier = Modifier.weight(1f))
                    if (!LocalLiquidGlass.current) VerticalRail(Modifier.height(28.dp))
                    Text(if (arabic) "الصحيح: $score / ${questions.size}" else if (french) "Justes : $score / ${questions.size}" else "Correct: $score / ${questions.size}", style = MaterialTheme.typography.labelLarge, color = BrandViolet, modifier = Modifier.padding(start = 10.dp))
                }
                Spacer(Modifier.height(10.dp))
                QuizProgress(index = index, total = questions.size)
                Spacer(Modifier.height(20.dp))
                androidx.compose.runtime.key(index) {
                    if (q.type == Question.TYPE_ORDER) {
                        OrderQuestion(q, arabic, onDone = { correct -> answered(q, correct) })
                    } else {
                        ChoiceQuestion(q, arabic, onDone = { correct -> answered(q, correct) })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = when { arabic -> "للنجاح: ${kotlin.math.ceil(questions.size * 0.8).toInt()} من ${questions.size}"; french -> "Réussite : ${kotlin.math.ceil(questions.size * 0.8).toInt()} bonnes réponses sur ${questions.size}"; else -> "Pass with ${kotlin.math.ceil(questions.size * 0.8).toInt()} of ${questions.size} correct" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceDim,
                )
                if (waitingForNext) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { advanceQuestion() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(if (arabic) "السؤال التالي" else if (french) "Question suivante" else "Next question")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(prompt: String) {
    val contentDirection = if (isRtlContent(prompt)) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .then(
                    if (LocalLiquidGlass.current) {
                        Modifier.liquidGlassMaterial(MaterialTheme.shapes.large).padding(20.dp)
                    } else Modifier
                ),
        ) {
            QuizContentText(
                text = prompt,
                style = MaterialTheme.typography.headlineSmall,
                color = OnSurfaceLight,
            )
            if (!LocalLiquidGlass.current) {
                Spacer(Modifier.height(14.dp))
                Hairline()
            }
        }
    }
}

@Composable
private fun ChoiceQuestion(q: Question, arabic: Boolean, onDone: (Boolean) -> Unit) {
    var selected by remember { mutableIntStateOf(-1) }
    val answered = selected >= 0

    val optionDirection = if (isRtlContent(q.options.joinToString(" ") + " " + q.prompt)) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        QuestionCard(prompt = q.prompt)
        Spacer(Modifier.height(if (LocalLiquidGlass.current) 30.dp else 24.dp))
        CompositionLocalProvider(LocalLayoutDirection provides optionDirection) {
        if (LocalLiquidGlass.current) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassMaterial(MaterialTheme.shapes.large),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                q.options.forEachIndexed { i, option ->
                    val isCorrect = i == q.answerIndex
                    val isSelected = i == selected
                    val rowColor = when {
                        answered && isCorrect -> TimerGreen.copy(alpha = 0.10f)
                        answered && isSelected -> TimerRed.copy(alpha = 0.10f)
                        else -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowColor)
                            .clickable(
                                enabled = !answered,
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.foundation.LocalIndication.current,
                            ) {
                                selected = i
                                onDone(isCorrect)
                            }
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            QuizContentText(
                                text = option,
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurfaceLight,
                                modifier = Modifier.weight(1f),
                            )
                            if (answered && (isCorrect || isSelected)) {
                                Text(if (isCorrect) "✓" else "×", color = if (isCorrect) TimerGreen else TimerRed, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (i < q.options.lastIndex) Hairline(Modifier.padding(start = 18.dp))
                }
            }
        } else q.options.forEachIndexed { i, option ->
            val isCorrect = i == q.answerIndex
            val borderColor = when {
                !answered -> SurfaceBorder
                isCorrect -> TimerGreen
                i == selected -> TimerRed
                else -> SurfaceBorder
            }
            val bg = when {
                !answered -> SurfaceElevated
                isCorrect -> TimerGreen.copy(alpha = 0.15f)
                i == selected -> TimerRed.copy(alpha = 0.15f)
                else -> SurfaceElevated
            }
            OutlinedButton(
                onClick = {
                    selected = i
                    onDone(isCorrect)
                },
                enabled = !answered,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, borderColor),
                shape = MaterialTheme.shapes.small,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = bg, contentColor = OnSurfaceLight),
            ) {
                QuizContentText(text = option, style = MaterialTheme.typography.titleMedium, color = OnSurfaceLight, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(if (LocalLiquidGlass.current) 20.dp else 12.dp))
        }
        }
        if (answered) {
            AnswerFeedback(
                correct = selected == q.answerIndex,
                correctAnswer = q.options[q.answerIndex],
                explanation = q.explanation,
                arabic = arabic,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderQuestion(q: Question, arabic: Boolean, onDone: (Boolean) -> Unit) {
    var chosen by remember { mutableStateOf(listOf<Int>()) }
    var submitted by remember { mutableStateOf(false) }
    val correctSentence = chosen.map { q.options[it] } == q.answerWords
    val remaining = q.options.indices.filter { it !in chosen }
    val wordDirection = if (isRtlContent(q.options.joinToString(" "))) LayoutDirection.Rtl else LayoutDirection.Ltr

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        QuestionCard(prompt = q.prompt)
        Spacer(Modifier.height(if (LocalLiquidGlass.current) 28.dp else 20.dp))

        CompositionLocalProvider(LocalLayoutDirection provides wordDirection) {
        // The sentence being built.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .liquidGlassMaterial(MaterialTheme.shapes.large)
                .border(
                    if (LocalLiquidGlass.current) 1.dp else 2.dp,
                    when {
                        !submitted -> BrandViolet
                        correctSentence -> TimerGreen
                        else -> TimerRed
                    },
                    MaterialTheme.shapes.large,
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chosen.forEach { wordIndex ->
                WordChip(
                    text = q.options[wordIndex],
                    filled = true,
                    enabled = !submitted,
                    onClick = { chosen = chosen - wordIndex },
                )
            }
            if (chosen.isEmpty()) {
                Text(
                    text = "Tap the words below in the right order",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceDim,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
        Spacer(Modifier.height(if (LocalLiquidGlass.current) 28.dp else 20.dp))

        // The word pool.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            remaining.forEach { wordIndex ->
                WordChip(
                    text = q.options[wordIndex],
                    filled = false,
                    enabled = !submitted,
                    onClick = { chosen = chosen + wordIndex },
                )
            }
        }
        Spacer(Modifier.height(if (LocalLiquidGlass.current) 28.dp else 20.dp))
        }

        if (submitted) {
            AnswerFeedback(
                correct = correctSentence,
                correctAnswer = q.answerWords.joinToString(" "),
                explanation = q.explanation,
                arabic = arabic,
            )
            Spacer(Modifier.height(12.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (chosen.isNotEmpty() && !submitted) {
                TextButton(onClick = { chosen = emptyList() }) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurfaceDim,
                    )
                }
                Spacer(Modifier.size(8.dp))
            }
            Button(
                onClick = {
                    submitted = true
                    onDone(correctSentence)
                },
                enabled = !submitted && remaining.isEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandViolet,
                    contentColor = if (LocalLiquidGlass.current) MaterialTheme.colorScheme.onPrimary else Color.White,
                    disabledContainerColor = BrandViolet.copy(alpha = 0.25f),
                    disabledContentColor = OnSurfaceDim,
                ),
                shape = if (LocalLiquidGlass.current) MaterialTheme.shapes.large else RoundedCornerShape(16.dp),
                modifier = Modifier.heightIn(min = 52.dp),
            ) {
                Text(
                    text = "Check",
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun AnswerFeedback(correct: Boolean, correctAnswer: String, explanation: String = "", arabic: Boolean = false) {
    val accent = if (correct) TimerGreen else TimerRed
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(if (LocalLiquidGlass.current) MaterialTheme.shapes.medium else RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = if (LocalLiquidGlass.current) 0.10f else 0.14f), if (LocalLiquidGlass.current) MaterialTheme.shapes.medium else RoundedCornerShape(12.dp))
            .border(if (LocalLiquidGlass.current) 1.dp else 2.dp, accent.copy(alpha = if (LocalLiquidGlass.current) 0.7f else 1f), if (LocalLiquidGlass.current) MaterialTheme.shapes.medium else RoundedCornerShape(12.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (arabic) { if (correct) "✓ إجابة صحيحة" else "✕ ليست الإجابة الصحيحة" } else if (correct) "✓  Correct!" else "✕  Not quite",
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (!correct) {
            Spacer(Modifier.height(6.dp))
                QuizContentText(
                text = if (arabic) "الإجابة الصحيحة: $correctAnswer" else "Correct answer: $correctAnswer",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurfaceLight,
                textAlign = TextAlign.Center,
            )
        }
        if (!correct && explanation.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            QuizContentText(explanation, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceDim, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WordChip(
    text: String,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    androidx.compose.material3.FilterChip(
        selected = filled,
        onClick = onClick,
        enabled = enabled,
        label = { QuizContentText(text, style = MaterialTheme.typography.titleMedium) },
    )
}

/** Choose paragraph direction from the text itself, independent of the app UI locale. */
@Composable
private fun QuizContentText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    textAlign: TextAlign? = null,
) {
    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.copy(textDirection = TextDirection.Content),
        textAlign = textAlign,
    )
}

private fun subjectArabic(subject: String): String = when (subject.lowercase()) {
    "german" -> "الألمانية"
    "english" -> "الإنجليزية"
    "math" -> "الرياضيات"
    "french" -> "الفرنسية"
    "physics" -> "الفيزياء"
    "svt" -> "علوم الحياة والأرض"
    else -> subject
}

private fun subjectFrench(subject: String): String = when (subject.lowercase()) {
    "german" -> "allemand"
    "english" -> "anglais"
    "math" -> "mathématiques"
    "french" -> "français"
    "physics" -> "physique"
    "svt" -> "sciences de la vie et de la terre"
    else -> subject
}

@Composable
private fun QuizProgress(index: Int, total: Int) {
    Row(Modifier.fillMaxWidth().height(12.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val color = when { i < index -> TimerGreen; i == index -> BrandViolet; else -> SurfaceBorder }
            Box(Modifier.weight(1f).height(if (i == index) 3.dp else 1.dp).background(color))
            if (i < total - 1) Spacer(Modifier.size(6.dp))
        }
    }
}

@Composable
private fun QuizResult(
    passed: Boolean,
    score: Int,
    total: Int,
    arabic: Boolean,
    onDone: () -> Unit,
) {
    val accent = if (passed) TimerGreen else TimerRed
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(24.dp)
            .then(
                if (LocalLiquidGlass.current) {
                    Modifier
                        .fillMaxWidth()
                        .liquidGlassMaterial(MaterialTheme.shapes.large)
                        .padding(24.dp)
                } else Modifier.padding(8.dp)
            ),
    ) {
        RulingLabel("${score}/${total}", if (arabic) { if (passed) "ناجح" else "حاول مجددًا" } else if (passed) "Passed" else "Try again")
        Spacer(Modifier.height(24.dp))
        Text(text = if (arabic) { if (passed) "وقت إضافي" else "واصل التدريب" } else if (passed) "A little more time" else "Keep practicing", style = MaterialTheme.typography.headlineMedium, color = OnSurfaceLight, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (passed) {
                "$score of $total correct. Enjoy your 15 minutes."
            } else {
                "$score of $total correct. Missed questions will come back. Next quiz in 10 minutes."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurfaceDim,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandViolet,
                contentColor = if (LocalLiquidGlass.current) MaterialTheme.colorScheme.onPrimary else Color.White,
            ),
            shape = if (LocalLiquidGlass.current) MaterialTheme.shapes.large else RoundedCornerShape(16.dp),
            modifier = Modifier.heightIn(min = 52.dp),
        ) {
            Text(
                text = if (passed) "Open the app" else "Back to the lock",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
