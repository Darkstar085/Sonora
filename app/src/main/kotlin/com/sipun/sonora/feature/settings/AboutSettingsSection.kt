package com.sipun.sonora.feature.settings

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.LocalAccentBrush
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraGlassBottomSheet
import com.sipun.sonora.ui.theme.isDarkUi
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import com.sipun.sonora.ui.theme.rememberGlassInnerColor

@Composable
internal fun AboutSettingsSection(
    appVersionName: String,
    onCheckForUpdates: () -> Unit,
    onShowSupport: () -> Unit = {},
    onShowLicense: () -> Unit = {},
) {
    val context = LocalContext.current
    val isDark = isDarkUi()
    val accent = MaterialTheme.colorScheme.primary
    val hairline = rememberAlphaHairlineColor()
    val heroShape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, heroShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (isDark) 0.16f else 0.10f),
                        Color.Transparent,
                    ),
                ),
                heroShape,
            )
            .border(0.85.dp, hairline, heroShape)
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            val appIcon = remember(context) {
                ContextCompat.getDrawable(context, R.drawable.sonora_icon_foreground)
                    ?.toBitmap()
                    ?.asImageBitmap()
            }
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = if (isDark) 0.18f else 0.12f),
            border = BorderStroke(
                0.75.dp,
                accent.copy(alpha = if (isDark) 0.32f else 0.24f),
            ),
        ) {
            Text(
                text = stringResource(R.string.about_version_format, appVersionName),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (isDark) Color.White else accent,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.about_sonora_detail),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        ConcentricPillButton(
            onClick = onCheckForUpdates,
            variant = PillVariant.Tonal,
            modifier = Modifier.fillMaxWidth(0.84f),
        ) {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.about_check_updates),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.about_update_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.settings_section_get_involved),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = accent,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
    )

    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.09f else 0.08f)
    SettingsGroupedCard {
        AboutLinkRow(
            icon = ImageVector.vectorResource(R.drawable.ic_github),
            title = stringResource(R.string.about_source_title),
            subtitle = stringResource(R.string.about_source_detail),
            onClick = { openExternalUri(context, SONORA_REPOSITORY) },
        )
        AboutRowDivider(dividerColor)
        AboutLinkRow(
            icon = Icons.Default.BugReport,
            title = stringResource(R.string.about_contact_title),
            subtitle = stringResource(R.string.about_contact_telegram_detail),
            onClick = { openExternalUri(context, "https://t.me/Darkstar085") },
        )
        AboutRowDivider(dividerColor)
        AboutLinkRow(
            icon = Icons.Default.Favorite,
            title = stringResource(R.string.about_support_title),
            subtitle = stringResource(R.string.about_support_detail),
            onClick = onShowSupport,
        )
        AboutRowDivider(dividerColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onShowLicense)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AboutIconTile(icon = Icons.Default.Info)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.about_license_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_license_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.about_copyright),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    val heartComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.love),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.about_made_with_prefix),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(4.dp))
        LottieAnimation(
            composition = heartComposition,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.about_made_with_suffix),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun AboutSupportSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDarkUi()) 0.09f else 0.08f)
    val cardShape = RoundedCornerShape(20.dp)
    SonoraGlassBottomSheet(onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.about_support_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(rememberGlassInnerColor(), cardShape)
                .border(0.85.dp, rememberAlphaHairlineColor(), cardShape),
        ) {
            AboutLinkRow(
                icon = ImageVector.vectorResource(R.drawable.ic_upi),
                title = stringResource(R.string.about_support_upi),
                subtitle = stringResource(R.string.about_support_upi_detail),
                onClick = {
                    onDismiss()
                    openExternalUri(context, "upi://pay?pa=darkstar085@upi&pn=Sonora&cu=INR")
                },
            )
            AboutRowDivider(dividerColor)
            AboutLinkRow(
                icon = ImageVector.vectorResource(R.drawable.ic_paypal),
                title = stringResource(R.string.about_support_paypal),
                subtitle = stringResource(R.string.about_support_paypal_detail),
                onClick = {
                    onDismiss()
                    openExternalUri(context, "https://paypal.me/Sipun")
                },
            )
            AboutRowDivider(dividerColor)
            AboutLinkRow(
                icon = ImageVector.vectorResource(R.drawable.ic_kofi),
                title = stringResource(R.string.about_support_kofi),
                subtitle = stringResource(R.string.about_support_kofi_detail),
                onClick = {
                    onDismiss()
                    openExternalUri(context, "https://ko-fi.com/darkstar085")
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        ConcentricPillButton(
            onClick = onDismiss,
            variant = PillVariant.Tonal,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_close),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun AboutLicenseSheet(onDismiss: () -> Unit) {
    val cardShape = RoundedCornerShape(20.dp)
    SonoraGlassBottomSheet(onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.about_license_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .clip(cardShape)
                .background(rememberGlassInnerColor(), cardShape)
                .border(0.85.dp, rememberAlphaHairlineColor(), cardShape)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.about_license_full_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(14.dp))
        ConcentricPillButton(
            onClick = onDismiss,
            variant = PillVariant.Tonal,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_close),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AboutIconTile(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AboutRowDivider(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 72.dp, end = 14.dp)
            .height(0.75.dp)
            .background(color),
    )
}

@Composable
private fun AboutIconTile(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(LocalAccentBrush.current),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

private fun openExternalUri(context: Context, uri: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()))
    }.onFailure {
        Toast.makeText(
            context,
            context.getString(R.string.about_no_app_found),
            Toast.LENGTH_SHORT,
        ).show()
    }
}
