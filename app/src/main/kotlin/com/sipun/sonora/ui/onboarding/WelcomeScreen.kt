package com.sipun.sonora.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sipun.sonora.R
import com.sipun.sonora.ui.theme.SonoraRed
import com.sipun.sonora.ui.theme.accentGradientTint
import com.sipun.sonora.ui.theme.classifyWindowLayout

@Composable
fun WelcomeScreen(
    onRequestMusicAccess: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "welcome_page",
                modifier = Modifier.fillMaxSize(),
            ) { currentPage ->
                when (currentPage) {
                    0 -> WelcomePage(
                        brand = true,
                        title = stringResource(R.string.welcome_title_1),
                        description = stringResource(R.string.welcome_description_1),
                        visual = { VinylVisual() },
                        button = stringResource(R.string.welcome_action_get_started),
                        onClick = { page = 1 },
                        page = page,
                    )

                    1 -> WelcomePage(
                        title = stringResource(R.string.welcome_title_2),
                        description = stringResource(R.string.welcome_description_2),
                        visual = { LibraryVisual() },
                        button = stringResource(R.string.action_continue),
                        onClick = { page = 2 },
                        page = page,
                    )

                    else -> WelcomePage(
                        title = stringResource(R.string.welcome_title_3),
                        description = stringResource(R.string.welcome_description_3),
                        visual = { PermissionVisual() },
                        button = stringResource(R.string.welcome_action_allow_music_access),
                        onClick = onRequestMusicAccess,
                        privacy = true,
                        page = page,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage(
    brand: Boolean = false,
    title: String,
    description: String,
    visual: @Composable () -> Unit,
    button: String,
    onClick: () -> Unit,
    privacy: Boolean = false,
    page: Int,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val layout = classifyWindowLayout(maxWidth, maxHeight)
        if (layout.useTwoPane) {
            Row(
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    visual()
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WelcomePageTextAndActions(
                        brand = brand,
                        title = title,
                        description = description,
                        button = button,
                        onClick = onClick,
                        privacy = privacy,
                        page = page,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!layout.isShortHeight) Modifier.weight(
                                1f,
                                fill = false
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    visual()
                }
                Spacer(Modifier.height(16.dp))
                WelcomePageTextAndActions(
                    brand = brand,
                    title = title,
                    description = description,
                    button = button,
                    onClick = onClick,
                    privacy = privacy,
                    page = page,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun WelcomePageTextAndActions(
    brand: Boolean,
    title: String,
    description: String,
    button: String,
    onClick: () -> Unit,
    privacy: Boolean,
    page: Int,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (brand) {
            Text(
                text = stringResource(R.string.brand_name),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Text(
            text = description,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (privacy) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SonoraRed.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SonoraRed,
                            modifier = Modifier.accentGradientTint()
                        )
                    }
                    Column {
                        Text(
                            stringResource(R.string.welcome_privacy_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            stringResource(R.string.welcome_privacy_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(if (index == page) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == page) SonoraRed
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                )
            }
        }

        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SonoraRed,
                contentColor = Color.White,
            ),
        ) {
            Text(
                text = button,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
