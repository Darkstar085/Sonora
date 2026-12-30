package com.sipun.sonora.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.glassEffect
import kotlinx.coroutines.launch
import kotlin.math.abs

val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }
val LocalInsideGlassBackdrop = staticCompositionLocalOf { false }
val LocalModalSheetCount = compositionLocalOf<MutableIntState?> { null }

enum class PillVariant { Tonal, Primary, Neutral }

@Composable
internal fun isDarkUi(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
internal fun rememberSonoraGlass(
    tint: Color = Color.Unspecified,
    interactive: Boolean = false,
    clear: Boolean = false,
    blurRadius: Dp? = null,
): Glass {
    val isDark = isDarkUi()
    return remember(isDark, tint, interactive, clear, blurRadius) {
        val base = if (clear) Glass.Clear else Glass.Regular
        var glass = base.copy(
            blurRadius = blurRadius ?: if (clear) 8.dp else 12.dp,
            refractionHeight = if (clear) 12.dp else 14.dp,
            refractionAmount = if (clear) 22.dp else 28.dp,
            dispersion = 0.03f,
            saturation = if (clear) 1.18f else 1.24f,
            brightness = when {
                isDark -> 0.02f
                clear -> 0.04f
                tint.isSpecified -> 0.06f
                else -> 0.14f
            },
            highlightIntensity = if (isDark) 1.25f else 1.18f,
        )
        glass = when {
            tint.isSpecified -> glass.tint(tint)
            isDark -> glass.tint(Color.White.copy(alpha = 0.06f))
            !clear -> glass.tint(Color.White.copy(alpha = 0.36f))
            else -> glass
        }
        if (interactive) glass = glass.interactive()
        if (!isDark) {
            glass = glass.copy(
                shadowRadius = if (tint.isSpecified) 10.dp else 8.dp,
                shadowOffset = if (tint.isSpecified) 3.dp else 2.dp,
                shadowOpacity = if (tint.isSpecified) 0.09f else 0.055f,
            )
        }
        glass
    }
}

@Composable
internal fun rememberSpecularBorderBrush(): Brush {
    val isDark = isDarkUi()
    return remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.06f),
                ),
                start = Offset.Zero,
                end = Offset(420f, 420f),
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color.White.copy(alpha = 0.45f),
                    Color.Black.copy(alpha = 0.08f),
                ),
                start = Offset.Zero,
                end = Offset(420f, 420f),
            )
        }
    }
}

@Composable
internal fun rememberAlphaHairlineColor(): Color =
    MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDarkUi()) 0.12f else 0.10f)

@Composable
internal fun rememberGlassOverlayTint(): Color {
    val isDark = isDarkUi()
    return if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.44f)
    } else {
        Color.White.copy(alpha = 0.34f)
    }
}

@Composable
internal fun rememberGlassInnerColor(): Color {
    val isDark = isDarkUi()
    return if (isDark) {
        Color.White.copy(alpha = 0.07f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    }
}

@Composable
internal fun Modifier.sonoraGlassSurface(
    shape: CornerBasedShape = CircleShape,
    tint: Color = Color.Unspecified,
    interactive: Boolean = false,
    clear: Boolean = false,
    blurRadius: Dp? = null,
    interactionSource: InteractionSource? = null,
    fallbackBackground: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
): Modifier {
    val backdrop = LocalGlassBackdrop.current
    val insideBackdrop = LocalInsideGlassBackdrop.current
    val borderBrush = rememberSpecularBorderBrush()
    val hairline = rememberAlphaHairlineColor()
    return if (backdrop != null && !insideBackdrop) {
        this
            .glassEffect(
                backdrop = backdrop,
                glass = rememberSonoraGlass(
                    tint = tint,
                    interactive = interactive,
                    clear = clear,
                    blurRadius = blurRadius,
                ),
                shape = shape,
                interactionSource = interactionSource,
            )
            .border(0.85.dp, borderBrush, shape)
    } else {
        this
            .clip(shape)
            .background(fallbackBackground, shape)
            .border(0.85.dp, hairline, shape)
    }
}

@Composable
internal fun SonoraBackdropBox(
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.glassBackdrop(backdrop)) {
        CompositionLocalProvider(LocalInsideGlassBackdrop provides true) {
            content()
        }
    }
}

@Composable
internal fun ConcentricPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: PillVariant = PillVariant.Tonal,
    height: Dp = 48.dp,
    inset: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outerRadius = height / 2f
    val innerRadius = (outerRadius - inset - 0.85.dp).coerceAtLeast(outerRadius / 2f)
    val outerShape = RoundedCornerShape(outerRadius)
    val innerShape = RoundedCornerShape(innerRadius)
    val (outerFill, outerBorder, innerFill, contentColor) = when (variant) {
        PillVariant.Tonal -> listOf(
            primary.copy(alpha = 0.08f),
            primary.copy(alpha = 0.24f),
            primary.copy(alpha = 0.16f),
            primary,
        )
        PillVariant.Primary -> listOf(
            primary.copy(alpha = 0.16f),
            primary.copy(alpha = 0.34f),
            primary,
            MaterialTheme.colorScheme.onPrimary,
        )
        PillVariant.Neutral -> listOf(
            onSurface.copy(alpha = 0.05f),
            onSurface.copy(alpha = 0.14f),
            onSurface.copy(alpha = 0.06f),
            onSurface,
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val hasGlass = LocalGlassBackdrop.current != null && !LocalInsideGlassBackdrop.current

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .then(
                if (hasGlass) {
                    Modifier.sonoraGlassSurface(
                        shape = outerShape,
                        tint = outerFill,
                        interactive = enabled,
                        interactionSource = interactionSource,
                    )
                } else {
                    Modifier
                        .clip(outerShape)
                        .background(outerFill, outerShape)
                        .border(0.85.dp, outerBorder, outerShape)
                },
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = if (hasGlass) null else ripple(),
                onClick = onClick,
            )
            .padding(inset),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(innerFill, innerShape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
}

@Composable
internal fun SonoraGlassBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = isDarkUi()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val startOffsetPx = with(density) { 420.dp.toPx() }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val offsetY = remember { Animatable(startOffsetPx) }
    val scale = remember { Animatable(0.92f) }
    val backdropAlpha = remember { Animatable(0f) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            offsetY.animateTo(
                0f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            )
        }
        launch {
            scale.animateTo(
                1f,
                spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
            )
        }
        launch { backdropAlpha.animateTo(1f, tween(220)) }
    }

    fun animateDismiss() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            launch { offsetY.animateTo(startOffsetPx, tween(220)) }
            launch { scale.animateTo(0.92f, tween(220)) }
            backdropAlpha.animateTo(0f, tween(220))
            onDismiss()
        }
    }

    BackHandler { animateDismiss() }

    val modalSheetCount = LocalModalSheetCount.current
    DisposableEffect(modalSheetCount) {
        modalSheetCount?.let { it.intValue += 1 }
        onDispose { modalSheetCount?.let { it.intValue = (it.intValue - 1).coerceAtLeast(0) } }
    }

    val sheetShape = RoundedCornerShape(30.dp)
    val dragFraction = (offsetY.value.coerceAtLeast(0f) / startOffsetPx).coerceIn(0f, 1f)
    val upwardStretch = if (offsetY.value < 0f) {
        (abs(offsetY.value) / with(density) { 300.dp.toPx() }).coerceIn(0f, 0.04f)
    } else {
        0f
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color.Black.copy(alpha = (if (isDark) 0.45f else 0.25f) * backdropAlpha.value * (1f - dragFraction)),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { animateDismiss() },
                ),
        )

        Box(
            modifier = modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = offsetY.value
                    scaleX = scale.value * (1f - upwardStretch * 0.55f)
                    scaleY = scale.value * (1f + upwardStretch)
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccumulator = offsetY.value },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val current = offsetY.value
                            val next = if (current + dragAmount < 0f) {
                                current + dragAmount * (0.28f / (1f + abs(current) / 90f))
                            } else {
                                current + dragAmount
                            }
                            dragAccumulator = next
                            scope.launch { offsetY.snapTo(next) }
                        },
                        onDragEnd = {
                            if (dragAccumulator > dismissThresholdPx) {
                                animateDismiss()
                            } else {
                                scope.launch {
                                    offsetY.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetY.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .sonoraGlassSurface(
                        shape = sheetShape,
                        tint = rememberGlassOverlayTint(),
                        blurRadius = 18.dp,
                        fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)),
                )
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                    LocalInsideGlassBackdrop provides true,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        content = content,
                    )
                }
            }
        }
    }
}
