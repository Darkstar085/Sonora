package com.sipun.sonora.feature.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.AccentGradient
import com.sipun.sonora.data.preferences.DynamicPalette
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.SonoraSwitch
import com.sipun.sonora.ui.theme.WallpaperPalette
import com.sipun.sonora.ui.theme.accentGradientColors
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.isDarkUi
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import com.sipun.sonora.ui.theme.wallpaperPalette

@Composable
internal fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    status: String,
    onClick: (() -> Unit)?,
) {
    SettingsRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = {
            Surface(
                color = if (status == stringResource(R.string.settings_permission_allowed)) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                },
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    status,
                    color = if (status == stringResource(R.string.settings_permission_allowed)) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        },
    )
}

@Composable
internal fun PlaybackSwitch(
    checked: Boolean,
    darkTheme: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SonoraSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CrossfadeSelector(
    seconds: Int,
    onSecondsChange: (Int) -> Unit,
) {
    var lastActiveSeconds by remember { mutableIntStateOf(if (seconds > 0) seconds else 6) }
    if (seconds > 0) lastActiveSeconds = seconds
    val enabled = seconds > 0

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconTile(icon = Icons.Default.SwapHoriz)
            Column(
                Modifier
                    .padding(start = 12.dp, end = 8.dp)
                    .weight(1f),
            ) {
                Text(
                    stringResource(R.string.settings_crossfade),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                AnimatedContent(
                    targetState = seconds,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "crossfade_value_label",
                ) { value ->
                    Text(
                        if (value == 0) {
                            stringResource(R.string.settings_crossfade_off)
                        } else {
                            androidx.compose.ui.res.pluralStringResource(
                                R.plurals.settings_crossfade_value,
                                value,
                                value,
                            )
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            SonoraSwitch(
                checked = enabled,
                onCheckedChange = { on ->
                    onSecondsChange(if (on) lastActiveSeconds.coerceIn(1, 12) else 0)
                },
            )
        }

        AnimatedVisibility(
            visible = enabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .border(0.85.dp, rememberAlphaHairlineColor(), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "1 s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    val sliderState = rememberSyncedSliderState(
                        seconds.coerceIn(1, 12).toFloat(),
                        1f..12f,
                        steps = 10,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val crossfadeInteraction = remember { MutableInteractionSource() }
                        Slider(
                            state = sliderState,
                            onValueChange = { onSecondsChange(kotlin.math.round(it).toInt().coerceIn(1, 12)) },
                            interactionSource = crossfadeInteraction,
                            thumb = { SonoraPillSliderThumb(crossfadeInteraction) },
                            track = { state ->
                                SonoraPillSliderTrack(
                                    fraction = ((state.value - 1f) / 11f).coerceIn(0f, 1f),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            (1..12).forEach { step ->
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (step <= seconds) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f),
                                        ),
                                )
                            }
                        }
                    }
                    Text(
                        text = "12 s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomColorSelector(
    color: Color,
    style: com.sipun.sonora.data.preferences.AccentStyle,
    gradient: com.sipun.sonora.data.preferences.AccentGradient,
    onColorChange: (Int) -> Unit,
    onStyleChange: (com.sipun.sonora.data.preferences.AccentStyle) -> Unit,
    onGradientChange: (com.sipun.sonora.data.preferences.AccentGradient) -> Unit,
    customGradientStart: Int,
    customGradientEnd: Int,
    onCustomGradientChange: (Int, Int) -> Unit,
) {
    val presetColors = listOf(
        Color(0xFFE92B2B),
        Color(0xFF2196F3),
        Color(0xFF5E5CE6),
        Color(0xFFAF52DE),
        Color(0xFFFF375F),
        Color(0xFFFF9F0A),
        Color(0xFF30D158),
        Color(0xFF40C8E0),
    )
    val gradients = remember {
        AccentGradient.entries
            .filterNot { it == AccentGradient.CUSTOM }
            .map { it to accentGradientColors(it) }
    }
    val hsv = remember(color) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) }
    }
    var hue by remember(color) { mutableFloatStateOf(hsv[0]) }
    var showCustomGradientEditor by remember { mutableStateOf(false) }
    val startHsv = remember(customGradientStart) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(customGradientStart, it) }
    }
    val endHsv = remember(customGradientEnd) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(customGradientEnd, it) }
    }
    var customStartHue by remember(showCustomGradientEditor, customGradientStart) {
        mutableFloatStateOf(startHsv[0])
    }
    var customStartValue by remember(showCustomGradientEditor, customGradientStart) {
        mutableFloatStateOf(startHsv[2].coerceIn(0.2f, 1f))
    }
    var customEndHue by remember(showCustomGradientEditor, customGradientEnd) {
        mutableFloatStateOf(endHsv[0])
    }
    var customEndValue by remember(showCustomGradientEditor, customGradientEnd) {
        mutableFloatStateOf(endHsv[2].coerceIn(0.2f, 1f))
    }
    val hueColors = remember {
        (0..360 step 30).map { Color.hsv(it.toFloat(), 0.78f, 0.92f) }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.settings_custom_color),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(R.string.settings_custom_color_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (style == com.sipun.sonora.data.preferences.AccentStyle.SOLID) {
                val hexLabel = remember(color) {
                    "#%06X".format(color.toArgb() and 0xFFFFFF)
                }
                Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(0.85.dp, color.copy(alpha = 0.30f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(color)
                                .border(0.5.dp, Color.White.copy(alpha = 0.45f), androidx.compose.foundation.shape.CircleShape),
                        )
                        Text(
                            text = hexLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                com.sipun.sonora.data.preferences.AccentStyle.SOLID,
                com.sipun.sonora.data.preferences.AccentStyle.GRADIENT,
            ).forEach { option ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (style == option) {
                                Modifier.background(
                                    LocalAccentBrush.current,
                                    RoundedCornerShape(14.dp)
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable { onStyleChange(option) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (style == option) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (style == option) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        },
                    ),
                ) {
                    Text(
                        text = stringResource(
                            if (option == com.sipun.sonora.data.preferences.AccentStyle.SOLID) {
                                R.string.settings_accent_solid
                            } else {
                                R.string.settings_accent_gradient
                            }
                        ),
                        modifier = Modifier.padding(vertical = 11.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = if (style == option) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (style == com.sipun.sonora.data.preferences.AccentStyle.GRADIENT) {
            Text(
                stringResource(R.string.settings_choose_gradient),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
            )
            gradients.chunked(4).forEach { rowGradients ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowGradients.forEach { (preset, colors) ->
                        val selected = gradient == preset
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onGradientChange(preset) }
                                .padding(bottom = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.horizontalGradient(colors))
                                    .then(
                                        if (selected) Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.onSurface,
                                            RoundedCornerShape(12.dp),
                                        ) else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = stringResource(R.string.action_selected),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Text(
                                stringResource(accentGradientLabelRes(preset)),
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    repeat(4 - rowGradients.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clickable { showCustomGradientEditor = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 64.dp, height = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(customGradientStart),
                                        Color(customGradientEnd)
                                    )
                                )
                            ),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_custom_gradient),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            stringResource(R.string.settings_custom_gradient_detail),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        stringResource(R.string.action_edit),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            if (showCustomGradientEditor) {
                val startColor = Color.hsv(customStartHue, 0.85f, customStartValue)
                val endColor = Color.hsv(customEndHue, 0.85f, customEndValue)
                AlertDialog(
                    onDismissRequest = { showCustomGradientEditor = false },
                    title = { Text(stringResource(R.string.settings_custom_gradient)) },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                startColor,
                                                endColor
                                            )
                                        )
                                    ),
                            )
                            Text(
                                stringResource(R.string.settings_gradient_start_hue),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Slider(
                                state = rememberSyncedSliderState(customStartHue, 0f..360f),
                                onValueChange = { customStartHue = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = startColor,
                                    activeTrackColor = startColor
                                ),
                            )
                            Text(
                                stringResource(R.string.settings_gradient_start_brightness),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Slider(
                                state = rememberSyncedSliderState(customStartValue, 0.2f..1f),
                                onValueChange = { customStartValue = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = startColor,
                                    activeTrackColor = startColor
                                ),
                            )
                            Text(
                                stringResource(R.string.settings_gradient_end_hue),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Slider(
                                state = rememberSyncedSliderState(customEndHue, 0f..360f),
                                onValueChange = { customEndHue = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = endColor,
                                    activeTrackColor = endColor
                                ),
                            )
                            Text(
                                stringResource(R.string.settings_gradient_end_brightness),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Slider(
                                state = rememberSyncedSliderState(customEndValue, 0.2f..1f),
                                onValueChange = { customEndValue = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = endColor,
                                    activeTrackColor = endColor
                                ),
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            onCustomGradientChange(startColor.toArgb(), endColor.toArgb())
                            onGradientChange(com.sipun.sonora.data.preferences.AccentGradient.CUSTOM)
                            onStyleChange(com.sipun.sonora.data.preferences.AccentStyle.GRADIENT)
                            showCustomGradientEditor = false
                        }) { Text(stringResource(R.string.settings_apply_gradient)) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showCustomGradientEditor = false
                        }) { Text(stringResource(R.string.action_cancel)) }
                    },
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                presetColors.forEach { preset ->
                    val isSelected = color.toArgb() == preset.toArgb()
                    val circle = androidx.compose.foundation.shape.CircleShape
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(circle)
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(preset.copy(alpha = 0.14f), circle)
                                        .border(2.dp, preset, circle)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                val presetHsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(preset.toArgb(), presetHsv)
                                hue = presetHsv[0]
                                onColorChange(preset.toArgb())
                            }
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(circle)
                                .background(preset, circle)
                                .border(
                                    0.85.dp,
                                    if (isSelected) Color.White.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                    circle,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val circle = androidx.compose.foundation.shape.CircleShape
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(circle)
                        .background(Brush.horizontalGradient(hueColors))
                        .border(0.75.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), circle),
                )
                val hueSliderState = rememberSyncedSliderState(hue, 0f..360f)
                val hueInteraction = remember { MutableInteractionSource() }
                val huePressed by hueInteraction.collectIsPressedAsState()
                val hueDragged by hueInteraction.collectIsDraggedAsState()
                val hueActive = huePressed || hueDragged
                val hueScale by animateFloatAsState(
                    targetValue = if (hueActive) 1.38f else 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                    label = "hue_thumb_scale",
                )
                val hueRingColor by animateColorAsState(
                    targetValue = if (hueActive) Color.White.copy(alpha = 0.45f) else Color.White,
                    animationSpec = tween(160),
                    label = "hue_thumb_ring",
                )
                Slider(
                    state = hueSliderState,
                    onValueChange = {
                        hue = it
                        onColorChange(
                            android.graphics.Color.HSVToColor(floatArrayOf(it, 0.78f, 0.92f)),
                        )
                    },
                    interactionSource = hueInteraction,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    scaleX = hueScale
                                    scaleY = hueScale
                                }
                                .shadow(
                                    elevation = if (hueActive) 8.dp else 3.dp,
                                    shape = circle,
                                    ambientColor = Color.Black.copy(alpha = 0.28f),
                                )
                                .clip(circle)
                                .background(hueRingColor, circle)
                                .border(2.dp, Color.White.copy(alpha = if (hueActive) 0.9f else 1f), circle)
                                .padding(4.dp)
                                .clip(circle)
                                .background(color, circle),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun PaletteSelector(
    seed: Color,
    darkTheme: Boolean,
    selected: DynamicPalette,
    onSelect: (DynamicPalette) -> Unit,
) {
    val palettes = DynamicPalette.entries

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            stringResource(R.string.settings_palette_style),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            palettes.forEach { palette ->
                PaletteCard(
                    palette = palette,
                    colors = wallpaperPalette(seed, palette, darkTheme),
                    selected = palette == selected,
                    onClick = { onSelect(palette) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun PaletteCard(
    palette: DynamicPalette,
    colors: WallpaperPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paletteColors = listOf(
        colors.primary,
        colors.secondary,
        colors.tertiary,
        colors.container,
    )

    Card(
        modifier = modifier
            .height(132.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (selected) 4.dp else 1.dp,
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            },
        ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(15.dp)),
            ) {
                paletteColors.forEachIndexed { index, color ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(color),
                    ) {
                        if (index < paletteColors.lastIndex) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.18f)),
                            )
                        }
                    }
                }
            }

            if (selected) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                        .size(28.dp),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 2.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SonoraPillSliderThumb(
    interactionSource: MutableInteractionSource? = null,
) {
    val isDark = isDarkUi()
    val pressed = interactionSource?.collectIsPressedAsState()?.value == true
    val dragged = interactionSource?.collectIsDraggedAsState()?.value == true
    val active = pressed || dragged
    val scaleX by animateFloatAsState(
        targetValue = if (active) 1.48f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "pill_thumb_scale_x",
    )
    val scaleY by animateFloatAsState(
        targetValue = if (active) 1.42f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "pill_thumb_scale_y",
    )
    val elevation by animateDpAsState(
        targetValue = if (active) 10.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f),
        label = "pill_thumb_elevation",
    )
    val fillColor by animateColorAsState(
        targetValue = if (active) {
            Color.White.copy(alpha = if (isDark) 0.24f else 0.44f)
        } else {
            Color.White
        },
        animationSpec = tween(160),
        label = "pill_thumb_fill",
    )
    val rimBrush = remember(active) {
        if (active) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.34f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.Black.copy(alpha = 0.08f),
                    Color.Black.copy(alpha = 0.08f),
                ),
            )
        }
    }
    Box(
        modifier = Modifier
            .size(width = 28.dp, height = 18.dp)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .shadow(elevation, CircleShape, ambientColor = Color.Black.copy(alpha = 0.30f))
            .clip(CircleShape)
            .background(fillColor, CircleShape)
            .border(if (active) 1.2.dp else 0.5.dp, rimBrush, CircleShape),
    )
}

@Composable
internal fun SonoraPillSliderTrack(fraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberSyncedSliderState(
    value: Float,
    trackRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
): SliderState {
    val state = remember { SliderState(value = value, steps = steps, trackRange = trackRange) }
    androidx.compose.runtime.LaunchedEffect(value) {
        if (kotlin.math.abs(state.value - value) > 0.01f) {
            state.value = value
        }
    }
    return state
}

internal const val SONORA_REPOSITORY = "https://github.com/Darkstar085/Sonora"

@Composable
internal fun SettingsIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(LocalAccentBrush.current),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconTile(icon = icon)
        Column(
            Modifier
                .padding(start = 12.dp)
                .weight(1f)
        ) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        trailing?.invoke()
    }
}

@Composable
internal fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconTile(icon = icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            },
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun SettingsGroupedCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

@StringRes
private fun accentGradientLabelRes(
    gradient: com.sipun.sonora.data.preferences.AccentGradient,
): Int = when (gradient) {
    com.sipun.sonora.data.preferences.AccentGradient.SUNSET -> R.string.gradient_preset_sunset
    com.sipun.sonora.data.preferences.AccentGradient.OCEAN -> R.string.gradient_preset_ocean
    com.sipun.sonora.data.preferences.AccentGradient.AURORA -> R.string.gradient_preset_aurora
    com.sipun.sonora.data.preferences.AccentGradient.PURPLE_HAZE -> R.string.gradient_preset_purple_haze
    com.sipun.sonora.data.preferences.AccentGradient.PEACH -> R.string.gradient_preset_peach
    com.sipun.sonora.data.preferences.AccentGradient.EMERALD -> R.string.gradient_preset_emerald
    com.sipun.sonora.data.preferences.AccentGradient.CHERRY -> R.string.gradient_preset_cherry
    com.sipun.sonora.data.preferences.AccentGradient.ROYAL -> R.string.gradient_preset_royal
    com.sipun.sonora.data.preferences.AccentGradient.AMBER -> R.string.gradient_preset_amber
    com.sipun.sonora.data.preferences.AccentGradient.MINT -> R.string.gradient_preset_mint
    com.sipun.sonora.data.preferences.AccentGradient.ROSE -> R.string.gradient_preset_rose
    com.sipun.sonora.data.preferences.AccentGradient.INDIGO -> R.string.gradient_preset_indigo
    com.sipun.sonora.data.preferences.AccentGradient.CUSTOM -> R.string.gradient_preset_custom
}
