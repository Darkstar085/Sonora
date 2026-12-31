package com.sipun.sonora.feature.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.data.media.AndroidMusicRepository
import com.sipun.sonora.data.preferences.LibraryPreferences
import com.sipun.sonora.ui.theme.ConcentricPillButton
import com.sipun.sonora.ui.theme.PillVariant
import com.sipun.sonora.ui.theme.SonoraGlassDialogOverlay
import com.sipun.sonora.ui.theme.SonoraSwitch
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.rememberAlphaHairlineColor
import com.sipun.sonora.ui.theme.rememberGlassInnerColor

@Composable
internal fun FolderManagementDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) { LibraryPreferences(context) }
    val repository = remember(context) { AndroidMusicRepository(context) }

    var discoveredFolders by remember { mutableStateOf<List<String>>(emptyList()) }
    var excludedFolders by remember { mutableStateOf(preferences.excludedFolders()) }
    val allFolders = remember(discoveredFolders, excludedFolders) {
        (discoveredFolders + excludedFolders)
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    LaunchedEffect(Unit) {
        discoveredFolders = repository.getAvailableFolders()
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val rawPath = android.net.Uri.decode(it.path ?: it.toString())
            val cleanPath = normalizeDocumentTreePath(rawPath)
            if (cleanPath.isNotBlank()) {
                preferences.addExcludedFolder(cleanPath)
                excludedFolders = preferences.excludedFolders()
                AndroidMusicRepository.notifyMetadataChanged()
            }
        }
    }

    SonoraGlassDialogOverlay(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_excluded_folders),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (excludedFolders.isEmpty()) {
                            stringResource(R.string.folder_none_excluded)
                        } else {
                            pluralStringResource(
                                R.plurals.excluded_folder_count,
                                excludedFolders.size,
                                excludedFolders.size,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { folderPickerLauncher.launch(null) }
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .accentGradientTint()
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_add_folder))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (allFolders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(R.string.folder_no_discovered),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allFolders, key = { it }) { folder ->
                            val isExcluded = folder in excludedFolders
                            val folderName = folder.substringAfterLast('/').ifBlank { folder }
                            val displayPath =
                                folder.removePrefix("/storage/emulated/0/").trimStart('/')

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = rememberGlassInnerColor(),
                                border = BorderStroke(0.85.dp, rememberAlphaHairlineColor()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsIconTile(icon = Icons.Default.Folder)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = folderName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!displayPath.equals(folderName, ignoreCase = true)) {
                                            Text(
                                                text = displayPath,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SonoraSwitch(
                                        checked = isExcluded,
                                        onCheckedChange = { checked ->
                                            if (checked) preferences.addExcludedFolder(folder)
                                            else preferences.removeExcludedFolder(folder)
                                            excludedFolders = preferences.excludedFolders()
                                            AndroidMusicRepository.notifyMetadataChanged()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ConcentricPillButton(
                onClick = onDismiss,
                variant = PillVariant.Tonal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_done))
            }
        }
    }
}

internal fun normalizeDocumentTreePath(rawPath: String): String {
    val treePart = rawPath.substringAfterLast("/tree/", rawPath).trimStart('/')
    val colonIdx = treePart.indexOf(':')
    if (colonIdx <= 0) return rawPath.trimEnd('/')
    val volume = treePart.substring(0, colonIdx)
    val rel = treePart.substring(colonIdx + 1).trim('/')
    val base = if (volume.equals("primary", ignoreCase = true)) {
        "/storage/emulated/0"
    } else {
        "/storage/$volume"
    }
    return if (rel.isEmpty()) base else "$base/$rel"
}
