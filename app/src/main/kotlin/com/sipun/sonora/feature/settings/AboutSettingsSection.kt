package com.sipun.sonora.feature.settings

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.LocalAccentBrush

@Composable
internal fun AboutSettingsSection(
    appVersionName: String,
    onCheckForUpdates: () -> Unit,
) {
    val context = LocalContext.current
    var showSupportSheet by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(72.dp),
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
                            .padding(8.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            ) {
                Text(
                    text = stringResource(R.string.about_version_format, appVersionName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.about_sonora_detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onCheckForUpdates,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(LocalAccentBrush.current),
            ) {
                Text(stringResource(R.string.about_check_updates))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.about_update_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Spacer(Modifier.height(18.dp))
    Text(
        text = stringResource(R.string.settings_section_get_involved),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
    )

    SettingsGroupedCard {
        SettingsRow(
            icon = ImageVector.vectorResource(R.drawable.ic_github),
            title = stringResource(R.string.about_source_title),
            subtitle = stringResource(R.string.about_source_detail),
            onClick = {
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, SONORA_REPOSITORY.toUri()),
                    )
                } catch (_: Exception) {
                }
            },
        )
        SettingsRow(
            icon = Icons.Default.BugReport,
            title = stringResource(R.string.about_contact_title),
            subtitle = stringResource(R.string.about_contact_telegram_detail),
            onClick = {
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, "https://t.me/Darkstar085".toUri()),
                    )
                } catch (_: Exception) {
                }
            },
        )
        SettingsRow(
            icon = Icons.Default.Favorite,
            title = stringResource(R.string.about_support_title),
            subtitle = stringResource(R.string.about_support_detail),
            onClick = { showSupportSheet = true },
        )
        SettingsRow(
            icon = Icons.Default.Info,
            title = stringResource(R.string.about_license_title),
            subtitle = stringResource(R.string.about_license_detail),
            onClick = {
                try {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            "$SONORA_REPOSITORY/blob/main/LICENSE".toUri(),
                        ),
                    )
                } catch (_: Exception) {
                }
            },
        )
    }

    val heartComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.love)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp, bottom = 16.dp),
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

    if (showSupportSheet) {
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
            onDismissRequest = { showSupportSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_support_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
                SettingsGroupedCard {
                    SettingsRow(
                        icon = ImageVector.vectorResource(R.drawable.ic_upi),
                        title = stringResource(R.string.about_support_upi),
                        subtitle = stringResource(R.string.about_support_upi_detail),
                        onClick = {
                            showSupportSheet = false
                            try {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "upi://pay?pa=darkstar085@upi&pn=Sonora&cu=INR".toUri(),
                                    ),
                                )
                            } catch (_: Exception) {
                            }
                        },
                    )
                    SettingsRow(
                        icon = ImageVector.vectorResource(R.drawable.ic_paypal),
                        title = stringResource(R.string.about_support_paypal),
                        subtitle = stringResource(R.string.about_support_paypal_detail),
                        onClick = {
                            showSupportSheet = false
                            try {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "https://paypal.me/Sipun".toUri(),
                                    ),
                                )
                            } catch (_: Exception) {
                            }
                        },
                    )
                    SettingsRow(
                        icon = ImageVector.vectorResource(R.drawable.ic_kofi),
                        title = stringResource(R.string.about_support_kofi),
                        subtitle = stringResource(R.string.about_support_kofi_detail),
                        onClick = {
                            showSupportSheet = false
                            try {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "https://ko-fi.com/darkstar085".toUri(),
                                    ),
                                )
                            } catch (_: Exception) {
                            }
                        },
                    )
                }
            }
        }
    }
}
