package com.deutschlock.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.deutschlock.app.ui.locale.Text

/** Card surface shared by app dialogs in both editorial and Liquid Glass themes. */
@Composable
internal fun Modifier.appDialogSurface(shape: Shape): Modifier {
    val glass = LocalLiquidGlass.current
    val darkGlass = LocalLiquidGlassAmoled.current
    val elevated = shadow(if (glass) 24.dp else 10.dp, shape)
    return if (glass) {
        val top = if (darkGlass) Color(0xFF2C2C2E) else Color.White
        val bottom = if (darkGlass) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
        elevated
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        top.copy(alpha = 0.97f),
                        bottom.copy(alpha = 0.95f),
                    ),
                ),
                shape,
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (darkGlass) 0.4f else 0.95f),
                        Color.White.copy(alpha = if (darkGlass) 0.08f else 0.2f),
                    ),
                ),
                shape,
            )
    } else {
        elevated
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(1.dp, SurfaceBorder, shape)
    }
}

/**
 * App-styled confirmation dialog. Standard themes use the editorial surface and hairline
 * treatment; Liquid Glass uses a frosted card with a bright rim and accent pill actions.
 */
@Composable
fun AppConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onDismissRequest: () -> Unit = onDismiss,
    icon: ImageVector = Icons.Rounded.WarningAmber,
) {
    val glass = LocalLiquidGlass.current
    val darkGlass = LocalLiquidGlassAmoled.current
    val shape = MaterialTheme.shapes.extraLarge
    val actionShape = RoundedCornerShape(percent = 50)
    val primary = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                )
                .imePadding()
                .padding(horizontal = 26.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .appDialogSurface(shape)
                    .padding(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(primary.copy(alpha = if (glass) 0.16f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = OnSurfaceLight,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceDim,
                )
                Spacer(Modifier.height(18.dp))
                Hairline()
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = actionShape,
                        border = BorderStroke(
                            1.dp,
                            if (glass) {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            } else {
                                SurfaceBorder
                            },
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (glass) {
                                if (darkGlass) Color.White.copy(alpha = 0.08f) else Color(0xFF1C1C1E).copy(alpha = 0.05f)
                            } else {
                                Color.Transparent
                            },
                            contentColor = OnSurfaceLight,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text(dismissLabel, maxLines = 1, fontWeight = FontWeight.Medium)
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = actionShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text(confirmLabel, maxLines = 1, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
