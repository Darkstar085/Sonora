package com.sipun.sonora.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sipun.sonora.R

@Composable
internal fun ExcludedFoldersSection(
    onOpenFolderDialog: () -> Unit,
) {
    SettingsGroupedCard {
        SettingsRow(
            icon = Icons.Default.FolderOff,
            title = stringResource(R.string.settings_excluded_folders),
            subtitle = stringResource(R.string.settings_excluded_folders_detail),
            onClick = onOpenFolderDialog,
        )
    }
}
