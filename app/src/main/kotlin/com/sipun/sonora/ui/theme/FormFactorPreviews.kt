package com.sipun.sonora.ui.theme

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.sipun.sonora.feature.settings.SettingsScreen
import com.sipun.sonora.ui.onboarding.WelcomeScreen

@Preview(
    name = "Phone",
    device = Devices.PHONE,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "PhoneLandscape",
    widthDp = 800,
    heightDp = 360,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "Foldable",
    device = Devices.FOLDABLE,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "Tablet",
    device = Devices.TABLET,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Preview(
    name = "Desktop",
    device = Devices.DESKTOP,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
annotation class FormFactorPreviews

@FormFactorPreviews
@Composable
fun WelcomeScreenFormFactorPreview() {
    SonoraTheme {
        WelcomeScreen(onRequestMusicAccess = {})
    }
}

@FormFactorPreviews
@Composable
fun SettingsScreenFormFactorPreview() {
    SonoraTheme {
        SettingsScreen()
    }
}
