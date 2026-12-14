package com.yorunuito.operamusic.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.ui.theme.OperaGreen
import com.yorunuito.operamusic.ui.theme.OperaGreenBright
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.pressScale(
    interactionSource: InteractionSource,
    gamingMode: Boolean,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    if (gamingMode) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun AnimatedFavoriteButton(
    isFavorite: Boolean,
    gamingMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint by animateColorAsState(
        targetValue = if (isFavorite) OperaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(if (gamingMode) 0 else 200),
        label = "favTint",
    )
    val scale by animateFloatAsState(
        targetValue = when {
            gamingMode -> 1f
            pressed -> 0.82f
            isFavorite -> 1.12f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "favScale",
    )

    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        interactionSource = interaction,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Favorite",
            tint = tint,
        )
    }
}

@Composable
fun AnimatedPlayPauseOrb(
    isPlaying: Boolean,
    gamingMode: Boolean,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPulseRing: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val cornerRadius by animateDpAsState(
        targetValue = if (!gamingMode && isPlaying) size * 0.34f else size * 0.5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "orbMorph",
    )

    val pulsePhase = if (showPulseRing && isPlaying && !gamingMode) {
        val inf = rememberInfiniteTransition(label = "orbPulse")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbHalo",
        )
        p
    } else 0f

    Box(
        modifier = modifier.size(if (showPulseRing) size + 16.dp else size),
        contentAlignment = Alignment.Center,
    ) {
        if (showPulseRing && isPlaying && !gamingMode) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        val s = 1f + (pulsePhase * 0.28f)
                        scaleX = s
                        scaleY = s
                        alpha = (1f - pulsePhase) * 0.38f
                    }
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(OperaGreen),
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .pressScale(interaction, gamingMode, pressedScale = 0.91f)
                .clip(RoundedCornerShape(cornerRadius))
                .background(OperaGreen)
                .clickable(interactionSource = interaction, indication = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (gamingMode) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color(0xFF080808),
                    modifier = Modifier.size(iconSize),
                )
            } else {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(140)))
                            .togetherWith(scaleOut(tween(110)) + fadeOut(tween(110)))
                    },
                    label = "playPauseIcon",
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color(0xFF080808),
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }
}

@Composable
fun AmbientAuroraBackdrop(
    isPlaying: Boolean,
    gamingMode: Boolean,
    modifier: Modifier = Modifier,
) {
    if (gamingMode) return
    val inf = rememberInfiniteTransition(label = "aurora")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 14_000 else 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "auroraAngle",
    )
    val breath by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auroraBreath",
    )
    val primaryAlpha = if (isPlaying) 0.22f else 0.13f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx1 = w * (0.35f + 0.18f * cos(angle))
        val cy1 = h * (0.28f + 0.12f * sin(angle))
        val r1 = maxOf(w, h) * 0.72f * breath
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(OperaGreen.copy(alpha = primaryAlpha), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = r1.coerceAtLeast(1f),
            ),
            center = Offset(cx1, cy1),
            radius = r1.coerceAtLeast(1f),
        )

        val cx2 = w * (0.72f - 0.15f * sin(angle))
        val cy2 = h * (0.58f + 0.14f * cos(angle))
        val r2 = maxOf(w, h) * 0.6f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(OperaGreenBright.copy(alpha = primaryAlpha * 0.55f), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = r2.coerceAtLeast(1f),
            ),
            center = Offset(cx2, cy2),
            radius = r2.coerceAtLeast(1f),
        )
    }
}

@Composable
fun LiveProgressTrack(
    progress: Float,
    isPlaying: Boolean,
    gamingMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val target = progress.coerceIn(0f, 1f)
    val smoothProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = if (gamingMode) 0 else 280, easing = LinearEasing),
        label = "progressTrack",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(smoothProgress)
                .height(3.dp)
                .background(
                    if (isPlaying && !gamingMode) {
                        Brush.horizontalGradient(listOf(OperaGreen, OperaGreenBright))
                    } else {
                        Brush.horizontalGradient(listOf(OperaGreen, OperaGreen))
                    },
                ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OperaEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(OperaGreen.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(OperaGreen.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OperaGreen,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (primaryLabel != null || secondaryLabel != null) {
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (primaryLabel != null && onPrimary != null) {
                        Button(
                            onClick = onPrimary,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OperaGreen,
                                contentColor = Color(0xFF080808),
                            ),
                        ) {
                            Text(primaryLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (secondaryLabel != null && onSecondary != null) {
                        OutlinedButton(onClick = onSecondary) {
                            Text(secondaryLabel)
                        }
                    }
                }
            }
        }
    }
}
