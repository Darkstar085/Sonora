package com.sipun.sonora.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassAppearance
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.glassEffect
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
class GlassOverlayHost {
    var owner by mutableStateOf<Any?>(null)
        private set
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set

    fun show(owner: Any? = null, overlay: @Composable () -> Unit) {
        this.owner = owner
        content = overlay
    }

    fun clear(owner: Any? = null) {
        if (owner == null || this.owner === owner) {
            this.owner = null
            content = null
        }
    }
}

val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }
val LocalInsideGlassBackdrop = staticCompositionLocalOf { false }
val LocalModalSheetCount = compositionLocalOf<MutableIntState?> { null }
val LocalLiquidGlassEnabled = compositionLocalOf { true }
val LocalGlassTint = compositionLocalOf { 0.42f }
val LocalGlassOverlayHost = compositionLocalOf<GlassOverlayHost?> { null }

data class SonoraMenuQuickAction(
    val icon: ImageVector,
    val label: String,
    val active: Boolean = false,
    val favoriteLottie: Boolean = false,
    val onClick: () -> Unit,
)

data class SonoraMenuItem(
    val icon: ImageVector,
    val label: String,
    val subtitle: String? = null,
    val destructive: Boolean = false,
    val dividerAbove: Boolean = false,
    val selected: Boolean = false,
    val onClick: () -> Unit,
)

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
    val glassTint = LocalGlassTint.current.coerceIn(0f, 1f)
    return remember(isDark, glassTint, tint, interactive, clear, blurRadius) {
        val base = if (clear) Glass.Clear else Glass.Regular
        val resolvedBlur = blurRadius ?: if (clear) {
            (6f + glassTint * 10f).dp
        } else {
            (8f + glassTint * 14f).dp
        }
        var glass = base.copy(
            blurRadius = resolvedBlur,
            appearance = if (isDark) GlassAppearance.Dark else GlassAppearance.Light,
            refractionHeight = if (clear) 12.dp else 14.dp,
            refractionAmount = if (clear) 24.dp else 30.dp,
            dispersion = 0.035f,
            saturation = if (clear) 1.24f else 1.32f,
            brightness = when {
                isDark -> 0.04f + glassTint * 0.04f
                clear -> 0.04f
                tint.isSpecified -> 0.06f
                else -> 0.08f + glassTint * 0.08f
            },
            highlightIntensity = if (isDark) 1.32f else 1.18f,
        )
        glass = when {
            tint.isSpecified -> glass.tint(tint)
            isDark -> glass.tint(Color.White.copy(alpha = 0.06f + glassTint * 0.14f))
            !clear -> glass.tint(Color.White.copy(alpha = 0.22f + glassTint * 0.36f))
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
    val glassTint = LocalGlassTint.current.coerceIn(0f, 1f)
    return if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.34f + glassTint * 0.34f)
    } else {
        Color.White.copy(alpha = 0.32f + glassTint * 0.40f)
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

private fun Modifier.blockSiblingTaps(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent()
            }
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
    borderBrush: Brush? = null,
    fallbackBackground: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
): Modifier {
    val glassEnabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalGlassBackdrop.current
    val insideBackdrop = LocalInsideGlassBackdrop.current
    val resolvedBorder = borderBrush ?: rememberSpecularBorderBrush()
    val hairline = rememberAlphaHairlineColor()
    return if (glassEnabled && backdrop != null && !insideBackdrop) {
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
            .border(0.85.dp, resolvedBorder, shape)
    } else {
        this
            .clip(shape)
            .background(fallbackBackground, shape)
            .border(0.85.dp, hairline, shape)
    }
}

fun Modifier.sonoraPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.95f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
        label = "sonora_press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun SonoraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
) {
    val isDark = isDarkUi()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> checkedTrackColor
            isDark -> Color.White.copy(alpha = 0.20f)
            else -> Color.Black.copy(alpha = 0.14f)
        },
        animationSpec = tween(220),
        label = "switch_track_color",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed) 30.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "switch_thumb_width",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (52.dp - 3.dp - thumbWidth) else 3.dp,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 380f),
        label = "switch_thumb_offset",
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .border(
                0.75.dp,
                if (checked) Color.White.copy(alpha = 0.18f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
                CircleShape,
            )
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(thumbWidth)
                .height(24.dp)
                .shadow(3.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.28f))
                .clip(CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

internal fun floatingMenuMaxHeightDp(
    screenHeightDp: Float,
    topSafeDp: Float = 48f,
    bottomSafeDp: Float = 36f,
): Float = (screenHeightDp - topSafeDp - bottomSafeDp).coerceAtLeast(240f)

@Composable
fun SonoraFloatingGlassMenu(
    quickActions: List<SonoraMenuQuickAction>,
    items: List<SonoraMenuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 84.dp,
    anchorRect: Rect? = null,
    headerTitle: String? = null,
    headerIcon: ImageVector? = null,
) {
    val isDark = isDarkUi()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(0.76f) }
    val alpha = remember { Animatable(0f) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                1f,
                spring(dampingRatio = 0.68f, stiffness = 460f),
            )
        }
        launch { alpha.animateTo(1f, tween(170)) }
    }

    fun animateDismiss(after: (() -> Unit)? = null) {
        if (dismissing) return
        dismissing = true
        scope.launch {
            launch { scale.animateTo(0.82f, tween(150)) }
            alpha.animateTo(0f, tween(150))
            after?.invoke()
            onDismiss()
        }
    }

    BackHandler { animateDismiss() }

    val modalSheetCount = LocalModalSheetCount.current
    DisposableEffect(modalSheetCount) {
        modalSheetCount?.let { it.intValue += 1 }
        onDispose { modalSheetCount?.let { it.intValue = (it.intValue - 1).coerceAtLeast(0) } }
    }

    val menuShape = RoundedCornerShape(28.dp)
    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.09f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val edgePadPx = with(density) { 14.dp.toPx() }
        val gapPx = with(density) { 8.dp.toPx() }
        val topSafePx = with(density) { 48.dp.toPx() }
        val bottomSafePx = with(density) { 36.dp.toPx() }
        val fallbackTopPx = with(density) { topPadding.toPx() }

        val estWidthPx = if (menuSize.width > 0) menuSize.width.toFloat() else with(density) { 268.dp.toPx() }
        val estHeightPx = if (menuSize.height > 0) menuSize.height.toFloat() else with(density) { 360.dp.toPx() }

        val openUpward: Boolean
        val targetX: Float
        val targetY: Float
        val originX: Float
        val originY: Float

        if (anchorRect != null) {
            val spaceBelow = screenHeightPx - bottomSafePx - anchorRect.bottom - gapPx
            val spaceAbove = anchorRect.top - topSafePx - gapPx
            openUpward = spaceBelow < estHeightPx && spaceAbove > spaceBelow

            val preferredX = anchorRect.right - estWidthPx
            targetX = preferredX.coerceIn(edgePadPx, (screenWidthPx - estWidthPx - edgePadPx).coerceAtLeast(edgePadPx))

            val preferredY = if (openUpward) {
                anchorRect.top - gapPx - estHeightPx
            } else {
                anchorRect.bottom + gapPx
            }
            targetY = preferredY.coerceIn(topSafePx, (screenHeightPx - estHeightPx - bottomSafePx).coerceAtLeast(topSafePx))

            originX = ((anchorRect.center.x - targetX) / estWidthPx).coerceIn(0.1f, 0.95f)
            originY = if (openUpward) 1f else 0f
        } else {
            openUpward = false
            targetX = (screenWidthPx - estWidthPx - edgePadPx).coerceAtLeast(edgePadPx)
            targetY = fallbackTopPx.coerceIn(topSafePx, (screenHeightPx - estHeightPx - bottomSafePx).coerceAtLeast(topSafePx))
            originX = 0.9f
            originY = 0f
        }

        val maxMenuHeightDp = floatingMenuMaxHeightDp(
            screenHeightDp = maxHeight.value,
        ).dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (isDark) 0.34f else 0.16f) * alpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { animateDismiss() },
                ),
        )

        Box(
            modifier = modifier
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .onSizeChanged { menuSize = it }
                .widthIn(min = 248.dp, max = 282.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(originX, originY)
                    scaleX = scale.value
                    scaleY = scale.value
                    translationY = (1f - scale.value) * (if (openUpward) 18f else -18f)
                    this.alpha = alpha.value
                }
                .shadow(
                    elevation = if (isDark) 24.dp else 18.dp,
                    shape = menuShape,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                )
                .clip(menuShape)
                .blockSiblingTaps(),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .sonoraGlassSurface(
                        shape = menuShape,
                        tint = rememberGlassOverlayTint(),
                        fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
            )
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                LocalInsideGlassBackdrop provides true,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxMenuHeightDp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                ) {
                    if (!headerTitle.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (headerIcon != null) {
                                Icon(
                                    imageVector = headerIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 4.dp)
                                .height(0.75.dp)
                                .background(dividerColor),
                        )
                    }
                    if (quickActions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickActions.forEach { action ->
                                val tileInteraction = remember { MutableInteractionSource() }
                                var tileFavoriteActive by remember(action.active, action.label) {
                                    mutableStateOf(action.active)
                                }
                                var favBurstKey by remember(action.label) { mutableIntStateOf(0) }
                                val tileTint = if (tileFavoriteActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .sonoraPressScale(tileInteraction, 0.92f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (tileFavoriteActive) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            } else {
                                                rememberGlassInnerColor()
                                            },
                                        )
                                        .clickable(
                                            interactionSource = tileInteraction,
                                            indication = ripple(),
                                            onClick = {
                                                if (action.favoriteLottie && !tileFavoriteActive) {
                                                    if (dismissing || favBurstKey > 0) return@clickable
                                                    tileFavoriteActive = true
                                                    favBurstKey += 1
                                                    action.onClick()
                                                } else {
                                                    if (favBurstKey > 0) return@clickable
                                                    animateDismiss(action.onClick)
                                                }
                                            },
                                        )
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (action.favoriteLottie) {
                                        com.sipun.sonora.ui.components.FavoriteLottieIcon(
                                            favorite = tileFavoriteActive,
                                            burstKey = favBurstKey,
                                            contentDescription = action.label,
                                            tint = tileTint,
                                            iconSize = 21.dp,
                                            lottieSize = 40.dp,
                                            speed = 1.8f,
                                            onBurstFinished = { animateDismiss() },
                                        )
                                    } else {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = action.label,
                                            tint = tileTint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = tileTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp)
                                .height(0.75.dp)
                                .background(dividerColor),
                        )
                    }

                    items.forEachIndexed { index, item ->
                        if (item.dividerAbove && index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .height(0.75.dp)
                                    .background(dividerColor),
                            )
                        }
                        val rowColor = when {
                            item.destructive -> MaterialTheme.colorScheme.error
                            item.selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val rowBg = if (item.selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.12f)
                        } else {
                            Color.Transparent
                        }
                        val rowInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (item.selected) 8.dp else 0.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(rowBg, RoundedCornerShape(14.dp))
                                .sonoraPressScale(rowInteraction, 0.97f)
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = ripple(),
                                    onClick = { animateDismiss(item.onClick) },
                                )
                                .padding(
                                    horizontal = if (item.selected) 10.dp else 18.dp,
                                    vertical = 12.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = rowColor,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = rowColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!item.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (item.selected) {
                                Spacer(Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SonoraGlassDialogOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackdropClick: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = isDarkUi()
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(0.94f) }
    val alpha = remember { Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 440f),
            )
        }
        launch { alpha.animateTo(1f, tween(180)) }
    }

    fun animateDismiss() {
        if (dismissing || !dismissOnBackdropClick) return
        dismissing = true
        scope.launch {
            launch { scale.animateTo(0.94f, tween(150)) }
            alpha.animateTo(0f, tween(150))
            onDismiss()
        }
    }

    BackHandler(enabled = true) {
        if (dismissOnBackdropClick) animateDismiss()
    }

    val modalSheetCount = LocalModalSheetCount.current
    DisposableEffect(modalSheetCount) {
        modalSheetCount?.let { it.intValue += 1 }
        onDispose { modalSheetCount?.let { it.intValue = (it.intValue - 1).coerceAtLeast(0) } }
    }

    val dialogShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (isDark) 0.44f else 0.22f) * alpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { animateDismiss() },
                ),
        )
        Box(
            modifier = modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .clip(dialogShape)
                .blockSiblingTaps(),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .sonoraGlassSurface(
                        shape = dialogShape,
                        tint = rememberGlassOverlayTint(),
                        fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
            )
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                LocalInsideGlassBackdrop provides true,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    content = content,
                )
            }
        }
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
internal fun SonoraHostedGlassDialog(
    onDismiss: () -> Unit,
    dismissOnBackdropClick: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val overlayHost = LocalGlassOverlayHost.current
    val owner = remember { Any() }
    val currentContent by rememberUpdatedState(content)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentDismissOnBackdrop by rememberUpdatedState(dismissOnBackdropClick)

    if (overlayHost != null) {
        LaunchedEffect(overlayHost) {
            overlayHost.show(owner) {
                SonoraGlassDialogOverlay(
                    onDismiss = {
                        overlayHost.clear(owner)
                        currentOnDismiss()
                    },
                    dismissOnBackdropClick = currentDismissOnBackdrop,
                    content = currentContent,
                )
            }
        }
        DisposableEffect(overlayHost) {
            onDispose { overlayHost.clear(owner) }
        }
    } else {
        SonoraGlassDialogOverlay(
            onDismiss = onDismiss,
            dismissOnBackdropClick = dismissOnBackdropClick,
            content = content,
        )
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
    val hasGlass = LocalLiquidGlassEnabled.current &&
        LocalGlassBackdrop.current != null &&
        !LocalInsideGlassBackdrop.current

    Box(
        modifier = modifier
            .height(height)
            .sonoraPressScale(interactionSource, 0.96f)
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
