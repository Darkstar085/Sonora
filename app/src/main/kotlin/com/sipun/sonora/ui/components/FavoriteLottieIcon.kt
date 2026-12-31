package com.sipun.sonora.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.sipun.sonora.R

@Composable
internal fun FavoriteLottieIcon(
    favorite: Boolean,
    burstKey: Int,
    contentDescription: String?,
    tint: Color,
    iconSize: Dp = 21.dp,
    lottieSize: Dp = 40.dp,
    speed: Float = 1f,
    onBurstFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.fav))
    val lottieState = rememberLottieAnimatable()

    LaunchedEffect(burstKey, composition) {
        if (burstKey > 0 && composition != null) {
            lottieState.animate(
                composition = composition,
                iterations = 1,
                speed = speed,
            )
            onBurstFinished?.invoke()
        }
    }

    Box(
        modifier = modifier.size(iconSize),
        contentAlignment = Alignment.Center,
    ) {
        if (lottieState.isPlaying && composition != null) {
            LottieAnimation(
                composition = composition,
                progress = { lottieState.progress },
                modifier = Modifier.requiredSize(lottieSize),
            )
        } else {
            Icon(
                imageVector = if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
