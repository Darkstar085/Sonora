package com.sipun.sonora.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MotionPhotosOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.AccentGradient
import com.sipun.sonora.data.preferences.AccentStyle
import com.sipun.sonora.data.preferences.AppTheme
import com.sipun.sonora.data.preferences.DynamicPalette
import com.sipun.sonora.data.preferences.ThemePreferences
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.SonoraSwitch
import com.sipun.sonora.ui.theme.isDarkUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceSettingsSection(
    themePreferences: ThemePreferences,
    selectedTheme: AppTheme,
    pureBlack: Boolean,
    dynamicColor: Boolean,
    wallpaperSeed: Color,
    darkTheme: Boolean,
    selectedPalette: DynamicPalette,
    customColor: Int,
    accentStyle: AccentStyle,
    accentGradient: AccentGradient,
    customGradientStart: Int,
    customGradientEnd: Int,
    liquidGlass: Boolean = true,
    glassTint: Float = 0.42f,
    animatedAlbumArt: Boolean = true,
    fullScreenAlbumArt: Boolean = true,
    paintEveryCover: Boolean = true,
) {
    SettingsGroupedCard {
        Text(
            text = stringResource(R.string.settings_section_appearance),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    AppTheme.DARK to stringResource(R.string.settings_theme_dark_short),
                    AppTheme.LIGHT to stringResource(R.string.settings_theme_light_short),
                    AppTheme.SYSTEM to stringResource(R.string.settings_theme_system_short),
                ).forEach { (mode, label) ->
                    val active = selectedTheme == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .then(
                                if (active) {
                                    Modifier.background(LocalAccentBrush.current)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                themePreferences.setTheme(mode)
                            },
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = darkTheme) {
            SettingsRow(
                icon = Icons.Default.DarkMode,
                title = stringResource(R.string.settings_pure_black),
                subtitle = stringResource(R.string.settings_pure_black_detail),
                trailing = {
                    SonoraSwitch(
                        checked = pureBlack,
                        onCheckedChange = themePreferences::setPureBlack,
                    )
                },
            )
        }

        SettingsRow(
            icon = Icons.Default.Palette,
            title = stringResource(R.string.settings_dynamic_color),
            subtitle = stringResource(R.string.settings_dynamic_color_detail),
            trailing = {
                SonoraSwitch(
                    checked = dynamicColor,
                    onCheckedChange = themePreferences::setDynamicColor,
                )
            },
        )
        if (dynamicColor) {
            PaletteSelector(
                seed = wallpaperSeed,
                darkTheme = darkTheme,
                selected = selectedPalette,
                onSelect = themePreferences::setDynamicPalette,
            )
        } else {
            CustomColorSelector(
                color = Color(customColor),
                style = accentStyle,
                gradient = accentGradient,
                onColorChange = { themePreferences.setCustomColor(it) },
                onStyleChange = themePreferences::setAccentStyle,
                onGradientChange = themePreferences::setAccentGradient,
                customGradientStart = customGradientStart,
                customGradientEnd = customGradientEnd,
                onCustomGradientChange = themePreferences::setCustomGradientColors,
            )
        }
    }

    Spacer(Modifier.height(14.dp))
    SettingsGroupedCard {
        Text(
            text = stringResource(R.string.settings_liquid_glass).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
        SettingsRow(
            icon = Icons.Default.BlurOn,
            title = stringResource(R.string.settings_liquid_glass),
            subtitle = stringResource(R.string.settings_liquid_glass_detail),
            trailing = {
                SonoraSwitch(
                    checked = liquidGlass,
                    onCheckedChange = themePreferences::setLiquidGlass,
                )
            },
        )
        AnimatedVisibility(
            visible = liquidGlass,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            GlassTintPreviewCard(
                tint = glassTint,
                onTintChange = themePreferences::setGlassTint,
            )
        }
    }

    AnimatedVisibility(
        visible = liquidGlass,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Column {
            Spacer(Modifier.height(14.dp))
            SettingsGroupedCard {
                Text(
                    text = stringResource(R.string.settings_section_now_playing),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
                SettingsRow(
                    icon = Icons.Default.MotionPhotosOn,
                    title = stringResource(R.string.settings_animated_album_art),
                    subtitle = stringResource(R.string.settings_animated_album_art_detail),
                    trailing = {
                        SonoraSwitch(
                            checked = animatedAlbumArt,
                            onCheckedChange = themePreferences::setAnimatedAlbumArt,
                        )
                    },
                )
                SettingsRow(
                    icon = Icons.Default.Fullscreen,
                    title = stringResource(R.string.settings_fullscreen_album_art),
                    subtitle = stringResource(R.string.settings_fullscreen_album_art_detail),
                    trailing = {
                        SonoraSwitch(
                            checked = fullScreenAlbumArt,
                            onCheckedChange = themePreferences::setFullScreenAlbumArt,
                        )
                    },
                )
                SettingsRow(
                    icon = Icons.Default.FormatPaint,
                    title = stringResource(R.string.settings_paint_every_cover),
                    subtitle = stringResource(R.string.settings_paint_every_cover_detail),
                    trailing = {
                        SonoraSwitch(
                            checked = paintEveryCover,
                            onCheckedChange = themePreferences::setPaintEveryCover,
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassTintPreviewCard(
    tint: Float,
    onTintChange: (Float) -> Unit,
) {
    val isDark = isDarkUi()
    val overlayColor = (if (isDark) Color(0xFF12141A) else Color.White).copy(
        alpha = if (isDark) 0.16f + tint * 0.56f else 0.24f + tint * 0.56f,
    )
    val contentColor = if (isDark) Color.White else Color(0xFF0F172A)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(22.dp))
                .drawBehind {
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1A103C), Color(0xFF0F172A)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF7A59), Color.Transparent),
                            center = Offset(size.width * 0.18f, size.height * 0.28f),
                            radius = size.width * 0.44f,
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.28f),
                        radius = size.width * 0.44f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFEC4899), Color.Transparent),
                            center = Offset(size.width * 0.52f, size.height * 0.85f),
                            radius = size.width * 0.42f,
                        ),
                        center = Offset(size.width * 0.52f, size.height * 0.85f),
                        radius = size.width * 0.42f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF38BDF8), Color.Transparent),
                            center = Offset(size.width * 0.86f, size.height * 0.24f),
                            radius = size.width * 0.44f,
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.24f),
                        radius = size.width * 0.44f,
                    )
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(overlayColor, CircleShape)
                    .border(
                        0.85.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDark) 0.52f else 0.90f),
                                Color.White.copy(alpha = if (isDark) 0.14f else 0.45f),
                            ),
                        ),
                        CircleShape,
                    )
                    .padding(start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFF8A5C), Color(0xFFEC4899)),
                            ),
                        ),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_now_playing),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(LocalAccentBrush.current, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_glass_clear),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val sliderState = rememberSyncedSliderState(tint, 0f..1f)
            val tintInteraction = remember { MutableInteractionSource() }
            Slider(
                state = sliderState,
                onValueChange = onTintChange,
                interactionSource = tintInteraction,
                modifier = Modifier.weight(1f),
                thumb = { SonoraPillSliderThumb(tintInteraction) },
                track = { state ->
                    SonoraPillSliderTrack(fraction = state.value.coerceIn(0f, 1f))
                },
            )
            Text(
                text = stringResource(R.string.settings_glass_tinted),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
