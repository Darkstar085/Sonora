package com.sipun.sonora.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.sonoraGlassSurface
import com.sipun.sonora.ui.theme.sonoraPressScale

@Composable
fun SonoraBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color? = null,
    overArtwork: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val artworkBorder = if (overArtwork) {
        remember {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.08f),
                ),
                start = Offset.Zero,
                end = Offset(160f, 160f),
            )
        }
    } else {
        null
    }
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .padding(start = 12.dp)
            .size(46.dp)
            .sonoraPressScale(interactionSource, 0.90f)
            .sonoraGlassSurface(
                shape = CircleShape,
                clear = true,
                interactive = true,
                interactionSource = interactionSource,
                borderBrush = artworkBorder,
                fallbackBackground = if (overArtwork) {
                    Color.Black.copy(alpha = 0.30f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
                },
            ),
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            tint = iconTint ?: Color.White,
            modifier = if (iconTint != null) Modifier else Modifier.accentGradientTint(),
        )
    }
}
