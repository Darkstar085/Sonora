package com.sipun.sonora.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.sonoraGlassSurface

@Composable
fun SonoraBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .padding(start = 8.dp)
            .size(46.dp)
            .sonoraGlassSurface(
                shape = CircleShape,
                clear = true,
                interactive = true,
                fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
            ),
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            tint = Color.White,
            modifier = Modifier.accentGradientTint(),
        )
    }
}
