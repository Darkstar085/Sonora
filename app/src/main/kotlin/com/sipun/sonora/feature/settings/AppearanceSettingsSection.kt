package com.sipun.sonora.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
                    Switch(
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
                Switch(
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
}
