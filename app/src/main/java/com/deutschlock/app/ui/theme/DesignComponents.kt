package com.deutschlock.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.MaterialTheme
import com.deutschlock.app.ui.locale.Text
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

internal data class LiquidGlassPressIndication(private val accent: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = LiquidGlassPressNode(interactionSource, accent)
}

private class LiquidGlassPressNode(
    private val interactionSource: InteractionSource,
    private val accent: Color,
) : Modifier.Node(), DrawModifierNode {
    private var activePress by mutableStateOf<PressInteraction.Press?>(null)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePress = interaction
                    is PressInteraction.Release -> if (activePress == interaction.press) activePress = null
                    is PressInteraction.Cancel -> if (activePress == interaction.press) activePress = null
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val press = activePress ?: return
        val center = press.pressPosition.takeUnless { it == Offset.Zero }
            ?: Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.66f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.11f), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.44f),
            radius = radius * 0.88f,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }

    override fun onDetach() {
        activePress = null
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = SurfaceBorder) {
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(color = color, start = androidx.compose.ui.geometry.Offset(0f, 0.5f), end = androidx.compose.ui.geometry.Offset(size.width, 0.5f), strokeWidth = 1f)
    }
}

@Composable
fun LiquidGlassGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalLiquidGlass.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Glass groups are individual cards. Keep a clear gutter when
            // callers place several groups back-to-back in a screen column.
            .then(if (glass) Modifier.padding(vertical = 10.dp) else Modifier)
            .then(
                if (glass) {
                    Modifier
                        .liquidGlassMaterial(MaterialTheme.shapes.large)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

@Composable
fun Modifier.liquidGlassMaterial(shape: Shape = MaterialTheme.shapes.large): Modifier {
    if (!LocalLiquidGlass.current) return this
    val dark = LocalLiquidGlassAmoled.current
    val fill = if (dark) Color(0xFF1C1C1E) else Color.White
    val alpha = if (dark) 0.74f else 0.64f
    return this
        .clip(shape)
        // Avoid sampling the root backdrop from every nested section. On some
        // Android renderers that creates a recursive RenderNode tree at launch.
        // The shared blurred wallpaper already provides the glass effect here.
        .background(fill.copy(alpha = alpha), shape)
        .border(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (dark) 0.34f else 0.78f),
                    Color.White.copy(alpha = if (dark) 0.12f else 0.3f),
                ),
            ),
            shape,
        )
}

@Composable
fun VerticalRail(modifier: Modifier = Modifier, color: Color = BrandViolet) {
    Canvas(modifier.width(1.dp)) {
        drawLine(color = color, start = androidx.compose.ui.geometry.Offset(0.5f, 0f), end = androidx.compose.ui.geometry.Offset(0.5f, size.height), strokeWidth = 1f)
    }
}

@Composable
fun RulingLabel(number: String, label: String, modifier: Modifier = Modifier) {
    if (LocalLiquidGlass.current) {
        Text(
            text = label,
            modifier = modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleSmall,
            color = OnSurfaceDim,
            fontWeight = FontWeight.Medium,
        )
    } else {
        Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(number, style = MaterialTheme.typography.labelSmall, color = BrandViolet, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceDim,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.5.sp,
            )
        }
    }
}

@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    if (!LocalLiquidGlass.current) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = BrandViolet),
        )
        return
    }

    val trackShape = RoundedCornerShape(percent = 50)
    val thumbShape = RoundedCornerShape(percent = 50)
    val thumbDragSource = remember { MutableInteractionSource() }
    val tapSource = remember { MutableInteractionSource() }
    val isDragging by thumbDragSource.collectIsDraggedAsState()
    val density = LocalDensity.current
    val travelPx = with(density) { 22.dp.toPx() }
    val baseHolderPx = with(density) { 24.dp.toPx() }
    val isPressed by tapSource.collectIsPressedAsState()
    val isHeld = isDragging || isPressed
    val thumbWidth by animateDpAsState(
        targetValue = if (isHeld) 34.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "Liquid switch thumb width",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isHeld) 22.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "Liquid switch thumb height",
    )
    val holderWidth by animateDpAsState(
        targetValue = if (isHeld) 40.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "Liquid switch glow holder width",
    )
    val restPosition by animateFloatAsState(
        targetValue = if (checked) travelPx else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 700f),
        label = "Liquid switch position",
    )
    val holderWidthPx = with(density) { holderWidth.toPx() }
    var dragPositionPx by remember { mutableFloatStateOf(if (checked) travelPx else 0f) }
    LaunchedEffect(checked, isDragging) {
        if (!isDragging) dragPositionPx = if (checked) travelPx else 0f
    }
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF34C759) else Color(0xFFD1D1D6),
        animationSpec = spring(dampingRatio = 1f, stiffness = 520f),
        label = "Liquid switch track color",
    )
    val heldGlowColor = if (checked) Color(0xFF34C759) else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(width = 58.dp, height = 44.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = tapSource,
                indication = null,
                onValueChange = onCheckedChange,
            ),
    ) {
        val trackModifier = Modifier
            .align(Alignment.Center)
            .size(width = 52.dp, height = 30.dp)
            .clip(trackShape)
            .background(trackColor)
        Box(trackModifier)

        val thumbModifier = Modifier
            .align(Alignment.CenterStart)
            .padding(start = 6.dp)
            .graphicsLayer {
                translationX = if (isHeld) {
                    dragPositionPx - (holderWidthPx - baseHolderPx) / 2f
                } else {
                    restPosition
                }
            }
            .size(holderWidth, 34.dp)
            .drawBehind {
                if (isHeld) {
                    val glowRadius = size.maxDimension * 0.9f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(heldGlowColor.copy(alpha = 0.34f), heldGlowColor.copy(alpha = 0.15f), Color.Transparent),
                            radius = glowRadius,
                        ),
                        radius = glowRadius,
                    )
                }
            }
            .draggable(
                state = rememberDraggableState { delta ->
                    dragPositionPx = (dragPositionPx + delta).coerceIn(0f, travelPx)
                },
                orientation = Orientation.Horizontal,
                interactionSource = thumbDragSource,
                onDragStarted = { dragPositionPx = if (checked) travelPx else 0f },
                onDragStopped = {
                    val next = dragPositionPx >= travelPx / 2f
                    if (next != checked) onCheckedChange(next)
                },
            )
        Box(thumbModifier, contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(thumbWidth, thumbHeight)
                    .shadow(2.dp, thumbShape)
                    .clip(thumbShape)
                    .background(Color.White, thumbShape)
                    .border(1.dp, Color.White.copy(alpha = 0.8f), thumbShape),
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLiquidGlass = LocalLiquidGlass.current
    val inactiveTrack = if (LocalLiquidGlassAmoled.current) Color(0xFF48484A) else Color(0xFFD1D1D6)
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = if (isLiquidGlass) inactiveTrack else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
    )
    if (!isLiquidGlass) {
        val interactionSource = remember { MutableInteractionSource() }
        val isDragging by interactionSource.collectIsDraggedAsState()
        val thumbWidth by animateDpAsState(if (isDragging) 30.dp else 20.dp, label = "Standard slider thumb width")
        val thumbHeight by animateDpAsState(if (isDragging) 24.dp else 20.dp, label = "Standard slider thumb height")
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            interactionSource = interactionSource,
            colors = colors,
            thumb = {
                Box(
                    Modifier
                        .size(thumbWidth, thumbHeight)
                        .graphicsLayer { alpha = if (isDragging) 0.98f else 0.94f }
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.88f), MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(percent = 50)),
                )
            },
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isDragging by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHeld = isDragging || isPressed
    val sliderGlowColor = MaterialTheme.colorScheme.primary
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        interactionSource = interactionSource,
        colors = colors,
        thumb = {
            Box(
                Modifier
                    .size(20.dp)
                    .drawBehind {
                        if (isHeld) {
                            val glowRadius = 24.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        sliderGlowColor.copy(alpha = 0.34f),
                                        sliderGlowColor.copy(alpha = 0.14f),
                                        Color.Transparent,
                                    ),
                                    radius = glowRadius,
                                ),
                                radius = glowRadius,
                            )
                        }
                    }
                    .graphicsLayer { scaleX = if (isHeld) 1.7f else 1f }
                    .shadow(2.dp, RoundedCornerShape(percent = 50))
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE5E5EA), RoundedCornerShape(percent = 50)),
            )
        },
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                modifier = Modifier.height(2.dp),
                colors = colors,
                thumbTrackGapSize = 0.dp,
                trackInsideCornerSize = 1.dp,
                drawStopIndicator = null,
            )
        },
    )
}

@Composable
fun RailRowDivider(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Hairline(Modifier.weight(1f), SurfaceBorder)
        Box(Modifier.width(12.dp), contentAlignment = Alignment.Center) {
            VerticalRail(Modifier.height(12.dp))
        }
        Hairline(Modifier.weight(1f), SurfaceBorder)
    }
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    dark: Boolean,
    backgroundEnabled: Boolean = false,
    backgroundId: String = LiquidGlassBackgrounds.DEFAULT_ID,
) {
    val base = if (dark) Color.Black else Color(0xFFF2F2F7)
    Box(modifier.fillMaxSize().background(base)) {
        if (backgroundEnabled) {
            Image(
                painter = painterResource(LiquidGlassBackgrounds.drawableFor(backgroundId)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    base.copy(alpha = if (dark) 0.64f else 0.42f),
                ),
            )
        }
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    if (LocalLiquidGlass.current) {
        Box(modifier.liquidGlassMaterial(shape)) { content() }
        return
    }
    val tint = if (dark) Color(0xFFB9D8FF) else Color.White
    val fill = if (dark) Color(0xAA27303C) else Color(0xA6FFFFFF)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = if (dark) 0.24f else 0.72f), fill, fill.copy(alpha = 0.76f)),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.72f), tint.copy(alpha = 0.18f)),
                ),
                shape = shape,
            ),
    ) {
        content()
    }
}
