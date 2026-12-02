package com.sipun.sonora.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.SonoraRed

@Composable
internal fun VinylVisual() {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val diameter = minOf(maxWidth * 0.85f, maxHeight.takeIf { it.value > 0f } ?: 280.dp, 280.dp)
            .coerceAtLeast(150.dp)
        Box(
            modifier = Modifier
                .size(diameter)
                .shadow(28.dp, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF3A1114), Color(0xFF170F10)),
                    ),
                    radius = radius * 1.25f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF252326), Color(0xFF080808)),
                    ),
                    radius = radius,
                )
                repeat(8) { index ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.055f),
                        radius = radius * (0.22f + index * 0.09f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
                    )
                }
                drawCircle(color = SonoraRed, radius = radius * 0.27f)
                drawCircle(color = Color(0xFF171214), radius = radius * 0.07f)
            }
            Box(
                modifier = Modifier
                    .size(diameter)
                    .border(1.dp, SonoraRed.copy(alpha = 0.35f), CircleShape),
            )
        }
    }
}

@Composable
internal fun LibraryVisual() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
        contentAlignment = Alignment.Center,
    ) {
        val centerWidth = minOf(maxWidth * 0.72f, 250.dp).coerceAtLeast(180.dp)
        LibraryCard(
            modifier = Modifier
                .width(centerWidth * 0.92f)
                .height(176.dp)
                .align(Alignment.CenterStart)
                .padding(start = 10.dp),
            title = stringResource(R.string.tab_artists),
            icon = Icons.Rounded.MusicNote,
        )
        LibraryCard(
            modifier = Modifier
                .width(centerWidth)
                .height(196.dp)
                .align(Alignment.Center),
            title = stringResource(R.string.tab_albums),
            icon = Icons.Rounded.Album,
            front = true,
        )
        LibraryCard(
            modifier = Modifier
                .width(centerWidth * 0.84f)
                .height(166.dp)
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp),
            title = stringResource(R.string.tab_playlists),
            icon = Icons.Rounded.LibraryMusic,
        )
    }
}

@Composable
internal fun LibraryCard(
    modifier: Modifier,
    title: String,
    icon: ImageVector,
    front: Boolean = false,
) {
    Surface(
        modifier = modifier
            .shadow(if (front) 22.dp else 8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp)),
        color = if (front) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (front) 5.dp else 1.dp,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = SonoraRed)
                Text(title, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArtworkTile(Color(0xFF7E1F28))
                ArtworkTile(Color(0xFF283E61))
                ArtworkTile(Color(0xFF4E4730))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArtworkTile(Color(0xFF3E5B54))
                ArtworkTile(Color(0xFF6C384D))
                ArtworkTile(Color(0xFF2D2D35))
            }
        }
    }
}

@Composable
internal fun ArtworkTile(color: Color) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(color, color.copy(alpha = 0.45f), Color(0xFF171717)),
                ),
            ),
    )
}

@Composable
internal fun PermissionVisual() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center,
    ) {
        val cardSize = minOf(maxWidth * 0.62f, 200.dp).coerceAtLeast(150.dp)
        Box(
            modifier = Modifier
                .size(cardSize)
                .clip(RoundedCornerShape(36.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(36.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(SonoraRed.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = SonoraRed,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(70.dp)
                .clip(CircleShape)
                .background(SonoraRed.copy(alpha = 0.18f))
                .border(1.dp, SonoraRed.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
