package com.deutschlock.app.ui.feedback

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.deutschlock.app.AppLinks
import com.deutschlock.app.BuildConfig
import com.deutschlock.app.ui.locale.Text
import com.deutschlock.app.ui.locale.localized
import com.deutschlock.app.ui.theme.BackgroundDark
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.LiquidGlassGroup
import com.deutschlock.app.ui.theme.LocalLiquidGlass
import com.deutschlock.app.ui.theme.LocalLiquidGlassAmoled
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.SurfaceBorder
import com.deutschlock.app.ui.theme.SurfaceElevated

private val emailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** Feedback form that opens the user's email app or GitHub Issues with the message prepared. */
@Composable
fun FeedbackScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val darkGlass = LocalLiquidGlassAmoled.current
    var email by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    val emailInvalid = email.isNotBlank() && !emailPattern.matches(email.trim())
    val canSend = message.isNotBlank() && !emailInvalid
    val actionShape = RoundedCornerShape(percent = 50)

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = if (glass) Color.Transparent else BackgroundDark,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (glass) {
                                if (darkGlass) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.62f)
                            } else {
                                SurfaceElevated
                            },
                        ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = localized("Back"),
                        tint = OnSurfaceLight,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Send feedback",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OnSurfaceLight,
                    )
                    Text(
                        text = "Share a question, bug, or feature idea.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceDim,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            LiquidGlassGroup {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(
                        text = "Your email",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurfaceLight,
                    )
                    Text(
                        text = "Optional — so I can reply to you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceDim,
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim() },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("name@example.com") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        isError = emailInvalid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        colors = feedbackFieldColors(),
                    )
                    if (emailInvalid) {
                        Text(
                            text = "Enter a valid email address or leave it empty.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Message",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurfaceLight,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
                        placeholder = { Text("Describe your question or feature idea…") },
                        minLines = 5,
                        maxLines = 8,
                        shape = MaterialTheme.shapes.medium,
                        colors = feedbackFieldColors(),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { sendViaEmail(context, email.trim(), message) },
                enabled = canSend,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = actionShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandViolet,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send via email", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { openGitHubIssue(context, email.trim(), message) },
                enabled = canSend,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = actionShape,
                border = BorderStroke(1.dp, SurfaceBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OnSurfaceLight),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Post on GitHub", fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Email opens your email app with your message ready to send.",
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "GitHub opens a new issue with your message filled in.",
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun feedbackFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = OnSurfaceLight,
    unfocusedTextColor = OnSurfaceLight,
    focusedBorderColor = BrandViolet,
    unfocusedBorderColor = SurfaceBorder,
    focusedPlaceholderColor = OnSurfaceDim,
    unfocusedPlaceholderColor = OnSurfaceDim,
    cursorColor = BrandViolet,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorCursorColor = MaterialTheme.colorScheme.error,
    errorTextColor = OnSurfaceLight,
)

private fun feedbackBody(email: String, message: String): String = buildString {
    append(message.trim())
    if (email.isNotBlank()) append("\n\nReply to: $email")
    append("\n\nSent from StudyLock ${BuildConfig.VERSION_NAME} on Android")
}

private fun sendViaEmail(context: Context, email: String, message: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(AppLinks.FEEDBACK_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "StudyLock feedback")
        putExtra(Intent.EXTRA_TEXT, feedbackBody(email, message))
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            localized("No email app found. Opening GitHub Issues instead."),
            Toast.LENGTH_LONG,
        ).show()
        openGitHubIssue(context, email, message)
    }
}

private fun openGitHubIssue(context: Context, email: String, message: String) {
    val url = AppLinks.GITHUB_NEW_ISSUE +
        "?title=" + Uri.encode("StudyLock feedback") +
        "&body=" + Uri.encode(feedbackBody(email, message))
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            localized("No app found to open GitHub."),
            Toast.LENGTH_LONG,
        ).show()
    }
}
