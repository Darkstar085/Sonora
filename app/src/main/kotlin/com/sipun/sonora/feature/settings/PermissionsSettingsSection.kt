package com.sipun.sonora.feature.settings

import android.Manifest
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sipun.sonora.R

@Composable
internal fun PermissionsSettingsSection(
    musicPermissionAllowed: Boolean,
    photoPermissionAllowed: Boolean,
    notificationPermissionAllowed: Boolean,
    mediaManagementAllowed: Boolean,
    ringtoneAllowed: Boolean,
    installUpdatesAllowed: Boolean,
    batteryUnrestricted: Boolean,
    onRequestPermission: (String) -> Unit,
    onOpenMediaManagement: () -> Unit,
    onOpenRingtoneSettings: () -> Unit,
    onOpenInstallUpdatesSettings: () -> Unit,
    onOpenBatterySettings: (Boolean) -> Unit,
) {
    SettingsGroupedCard {
        if (!musicPermissionAllowed) {
            SettingsPermissionRow(
                icon = Icons.Default.MusicNote,
                title = stringResource(R.string.settings_permission_music),
                subtitle = stringResource(R.string.settings_permission_music_detail),
                status = stringResource(R.string.settings_permission_allow),
                onClick = {
                    onRequestPermission(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_AUDIO
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        },
                    )
                },
            )
        }
        if (!photoPermissionAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsPermissionRow(
                icon = Icons.Default.Image,
                title = stringResource(R.string.settings_permission_photos),
                subtitle = stringResource(R.string.settings_permission_photos_detail),
                status = stringResource(R.string.settings_permission_allow),
                onClick = { onRequestPermission(Manifest.permission.READ_MEDIA_IMAGES) },
            )
        }
        if (!notificationPermissionAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsPermissionRow(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.settings_permission_notifications),
                subtitle = stringResource(R.string.settings_permission_notifications_detail),
                status = stringResource(R.string.settings_permission_allow),
                onClick = { onRequestPermission(Manifest.permission.POST_NOTIFICATIONS) },
            )
        }

        SettingsPermissionRow(
            icon = Icons.Default.Edit,
            title = stringResource(R.string.settings_permission_media_edit),
            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                stringResource(R.string.settings_permission_media_edit_detail)
            } else {
                stringResource(R.string.settings_permission_media_ondemand)
            },
            status = when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> stringResource(R.string.settings_permission_ondemand)
                mediaManagementAllowed -> stringResource(R.string.settings_permission_allowed)
                else -> stringResource(R.string.settings_permission_allow)
            },
            onClick = onOpenMediaManagement,
        )
        SettingsPermissionRow(
            icon = Icons.Default.Phone,
            title = stringResource(R.string.settings_permission_ringtone),
            subtitle = stringResource(R.string.settings_permission_ringtone_detail),
            status = if (ringtoneAllowed) {
                stringResource(R.string.settings_permission_allowed)
            } else {
                stringResource(R.string.settings_permission_allow)
            },
            onClick = onOpenRingtoneSettings,
        )
        SettingsPermissionRow(
            icon = Icons.Default.SystemUpdate,
            title = stringResource(R.string.settings_permission_install_updates),
            subtitle = stringResource(R.string.settings_permission_install_updates_detail),
            status = if (installUpdatesAllowed) {
                stringResource(R.string.settings_permission_allowed)
            } else {
                stringResource(R.string.settings_permission_allow)
            },
            onClick = onOpenInstallUpdatesSettings,
        )
        SettingsPermissionRow(
            icon = Icons.Default.BatteryFull,
            title = stringResource(R.string.settings_unrestricted_battery),
            subtitle = stringResource(R.string.settings_unrestricted_battery_detail),
            status = if (batteryUnrestricted) {
                stringResource(R.string.settings_permission_allowed)
            } else {
                stringResource(R.string.settings_permission_allow)
            },
            onClick = { onOpenBatterySettings(!batteryUnrestricted) },
        )
    }
}
