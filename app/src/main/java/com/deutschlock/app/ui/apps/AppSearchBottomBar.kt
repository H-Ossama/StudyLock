package com.deutschlock.app.ui.apps

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.deutschlock.app.ui.locale.Text
import com.deutschlock.app.ui.locale.localized
import com.deutschlock.app.ui.theme.BrandViolet
import com.deutschlock.app.ui.theme.OnSurfaceDim
import com.deutschlock.app.ui.theme.OnSurfaceLight
import com.deutschlock.app.ui.theme.SurfaceBorder
import com.deutschlock.app.ui.theme.SurfaceDark
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

/** Shared search input content used by both themed and Liquid Glass bottom bars. */
@Composable
private fun AppSearchFieldContent(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = modifier.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = OnSurfaceDim,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f).onFocusChanged { onFocusChanged(it.isFocused) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurfaceLight, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(BrandViolet),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { focusManager.clearFocus() },
                onDone = { focusManager.clearFocus() },
            ),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search installed apps",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OnSurfaceDim,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = localized("Clear search"),
                    tint = OnSurfaceDim,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Spacer(Modifier.width(4.dp))
        }
    }
}

/**
 * Bottom search pill shared by the standard and Liquid Glass themes.
 * It rests as a compact centered pill, expands horizontally and trims a little height
 * when focused, and follows the keyboard without resizing the app list.
 */
@Composable
private fun BottomSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    glass: Boolean,
    backdrop: LayerBackdrop? = null,
    dark: Boolean = false,
    frost: Int = 0,
    distortion: Int = 0,
) {
    var focused by remember { mutableStateOf(false) }
    val capsuleShape = RoundedCornerShape(percent = 50)
    val widthSpec = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
    val heightSpec = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val restingWidth = (maxWidth * 0.68f).coerceAtMost(340.dp)
        val focusedWidth = maxWidth.coerceAtMost(620.dp)
        val pillWidth by animateDpAsState(
            targetValue = if (focused) focusedWidth else restingWidth,
            animationSpec = widthSpec,
            label = "search pill width",
        )
        val pillHeight by animateDpAsState(
            targetValue = if (focused) 50.dp else 56.dp,
            animationSpec = heightSpec,
            label = "search pill height",
        )
        Box(
            modifier = Modifier
                .padding(bottom = 10.dp)
                .width(pillWidth)
                .height(pillHeight),
        ) {
            if (glass) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBackdrop(
                            backdrop = backdrop!!,
                            shape = { capsuleShape },
                            effects = {
                                val frostAmount = frost.coerceIn(0, 100) / 100f
                                val distortionAmount = distortion.coerceIn(0, 100) / 100f
                                blur(2f + 30f * frostAmount)
                                vibrancy()
                                lens(
                                    refractionHeight = 22f + 10f * distortionAmount,
                                    refractionAmount = 24f + 16f * distortionAmount,
                                    depthEffect = true,
                                    chromaticAberration = distortionAmount >= 0.86f,
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = 0.8f) },
                            onDrawSurface = {
                                val frostAmount = frost.coerceIn(0, 100) / 100f
                                val tintAlpha = 0.05f + 0.36f * frostAmount
                                drawRect((if (dark) Color(0xFF10141B) else Color.White).copy(alpha = tintAlpha))
                            },
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.68f), Color.White.copy(alpha = 0.08f))),
                            capsuleShape,
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(capsuleShape)
                        .background(SurfaceDark)
                        .border(1.dp, SurfaceBorder, capsuleShape),
                )
            }
            AppSearchFieldContent(
                query = query,
                onQueryChange = onQueryChange,
                onFocusChanged = { focused = it },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Medium centered pill search bar matching the standard dark/light theme. */
@Composable
fun ThemedBottomSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    BottomSearchBar(query = query, onQueryChange = onQueryChange, glass = false)
}

/** Medium centered pill search bar using the same Liquid Glass treatment as the bottom navbar. */
@Composable
fun GlassBottomSearchBar(
    backdrop: LayerBackdrop,
    query: String,
    onQueryChange: (String) -> Unit,
    dark: Boolean,
    frost: Int,
    distortion: Int,
) {
    BottomSearchBar(
        query = query,
        onQueryChange = onQueryChange,
        glass = true,
        backdrop = backdrop,
        dark = dark,
        frost = frost,
        distortion = distortion,
    )
}
