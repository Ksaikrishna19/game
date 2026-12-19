package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GamePhase
import com.example.game.HudState
import com.example.game.RAPID_FIRE_DURATION
import com.example.game.SHIELD_DURATION
import com.example.ui.theme.AmberHp
import com.example.ui.theme.CoralBlaze
import com.example.ui.theme.CoralBlazeDark
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.InkOutline
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanBright
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldLight
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.delay

@Composable
fun ArcadeActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CoralBlaze,
    lipColor: Color = CoralBlazeDark,
    contentColor: Color = Color.White,
    testTag: String = "arcade_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateFloatAsState(
        targetValue = if (pressed) 4f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "btnPress",
    )
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .height(58.dp)
            .widthIn(min = 160.dp)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(lipColor)
                .border(3.dp, InkOutline, shape),
        )
        // Top tactile face
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .offset(y = pressOffset.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(containerColor.copy(alpha = 0.96f), containerColor),
                    ),
                )
                .border(3.dp, InkOutline, shape)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp),
                color = contentColor,
            )
        }
    }
}

@Composable
fun HoldControlButton(
    icon: ImageVector,
    contentDescription: String,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    sizeDp: Dp = 74.dp,
    shape: Shape = CircleShape,
    containerColor: Color = DeepIndigo.copy(alpha = 0.78f),
    pressedColor: Color = SkyCyan,
    accentLip: Color = InkOutline,
    iconTint: Color = WarmCream,
    testTag: String,
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "holdScale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isPressed) pressedColor else containerColor,
        animationSpec = tween(70),
        label = "holdBg",
    )

    Box(
        modifier = modifier
            .size(sizeDp)
            .scale(scale)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    isPressed = false
                    onHoldChanged(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Depth ring
        Box(
            modifier = Modifier
                .size(sizeDp)
                .offset(y = if (isPressed) 1.dp else 4.dp)
                .clip(shape)
                .background(accentLip.copy(alpha = 0.85f)),
        )
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(shape)
                .background(bgColor)
                .border(3.dp, WarmCream.copy(alpha = if (isPressed) 1f else 0.78f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isPressed) DeepIndigo else iconTint,
                    modifier = Modifier.size(if (label != null) sizeDp * 0.40f else sizeDp * 0.50f),
                )
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (isPressed) DeepIndigo else iconTint,
                    )
                }
            }
        }
    }
}

@Composable
fun TopHudBar(
    hud: HudState,
    onToggleMute: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    isWide: Boolean = false,
) {
    var scorePop by remember { mutableStateOf(false) }
    LaunchedEffect(hud.lastScoreGainId) {
        if (hud.lastScoreGainId > 0) {
            scorePop = true
            delay(130)
            scorePop = false
        }
    }
    val scoreScale by animateFloatAsState(
        targetValue = if (scorePop) 1.14f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scoreScale",
    )

    val hpFraction = (hud.health.toFloat() / hud.maxHealth).coerceIn(0f, 1f)
    val animatedHp by animateFloatAsState(
        targetValue = hpFraction,
        animationSpec = tween(180),
        label = "hpFill",
    )
    val hpColor by animateColorAsState(
        targetValue = when {
            hpFraction > 0.55f -> EmeraldHp
            hpFraction > 0.28f -> AmberHp
            else -> CrimsonHp
        },
        animationSpec = tween(200),
        label = "hpColor",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isWide) 24.dp else 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Score + Combo + Wave
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepIndigo.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .scale(scoreScale)
                        .border(2.5.dp, InkOutline, RoundedCornerShape(16.dp))
                        .testTag("score_counter"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = SunGold,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = hud.score.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                            color = WarmCream,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = hud.combo >= 2 && hud.phase == GamePhase.PLAYING,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SunGold,
                        modifier = Modifier.border(2.dp, InkOutline, RoundedCornerShape(14.dp)),
                    ) {
                        Text(
                            text = stringResource(R.string.label_combo, hud.combo),
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepIndigo,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SkyCyanBright.copy(alpha = 0.92f),
                        modifier = Modifier
                            .border(2.dp, InkOutline, RoundedCornerShape(14.dp))
                            .testTag("level_badge"),
                    ) {
                        Text(
                            text = stringResource(R.string.label_level, hud.level),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepIndigo,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Right: Sound, Restart, Pause (minimum 48.dp touch targets!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("mute_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DeepIndigo.copy(alpha = 0.84f))
                            .border(2.dp, InkOutline, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (hud.isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (hud.isMuted) R.string.cd_sound_off else R.string.cd_sound_on,
                            ),
                            tint = WarmCream,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
                    IconButton(
                        onClick = onRestart,
                        modifier = Modifier.testTag("hud_restart_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepIndigo.copy(alpha = 0.84f))
                                .border(2.dp, InkOutline, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_restart),
                                tint = SunGoldLight,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("pause_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepIndigo.copy(alpha = 0.84f))
                                .border(2.dp, InkOutline, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (hud.phase == GamePhase.PAUSED) {
                                    Icons.Rounded.PlayArrow
                                } else {
                                    Icons.Rounded.Pause
                                },
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = WarmCream,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Second row during active play: Health bar (with trailing damage drain) + active power-up timers
        if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
            var playerHitPulse by remember { mutableStateOf(false) }
            LaunchedEffect(hud.lastDamageId) {
                if (hud.lastDamageId > 0) {
                    playerHitPulse = true
                    delay(180)
                    playerHitPulse = false
                }
            }
            val playerGhostHp by animateFloatAsState(
                targetValue = hpFraction,
                animationSpec = tween(durationMillis = 520, delayMillis = 120),
                label = "playerHpGhost",
            )
            val hpShakeScale by animateFloatAsState(
                targetValue = if (playerHitPulse) 1.07f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "hpShake",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .scale(hpShakeScale)
                        .widthIn(max = if (isWide) 240.dp else 196.dp)
                        .fillMaxWidth(0.58f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DeepIndigo.copy(alpha = 0.88f))
                        .border(
                            2.5.dp,
                            if (playerHitPulse) CrimsonHp else InkOutline,
                            RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("health_bar"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = stringResource(R.string.label_health),
                        tint = if (playerHitPulse) Color.White else hpColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.35f)),
                    ) {
                        // Trailing damage drain chunk
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(playerGhostHp.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(6.dp))
                                .background(SunGoldLight),
                        )
                        // Live HP fill
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedHp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (playerHitPulse) Color.White else hpColor),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${hud.health}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmCream,
                    )
                }

                // Active Power-Up Chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hud.rapidFireRemaining > 0f) {
                        PowerUpTimerChip(
                            icon = Icons.Rounded.Bolt,
                            label = stringResource(R.string.label_rapid),
                            fraction = hud.rapidFireRemaining / RAPID_FIRE_DURATION,
                            accent = SunGold,
                        )
                    }
                    if (hud.shieldRemaining > 0f) {
                        PowerUpTimerChip(
                            icon = Icons.Rounded.Shield,
                            label = stringResource(R.string.label_shield),
                            fraction = hud.shieldRemaining / SHIELD_DURATION,
                            accent = SkyCyanBright,
                        )
                    }
                }
            }

            // Third row: Compact active Level Task progress pill
            if (hud.phase == GamePhase.PLAYING) {
                LevelTaskProgressPill(
                    level = hud.level,
                    taskLabel = hud.taskLabel,
                    progress = hud.taskProgress,
                    target = hud.taskTarget,
                    isWide = isWide,
                )
            }

            // Fourth row: Live Target Damage Health Bar when our firing weapon hits an enemy!
            AnimatedVisibility(
                visible = hud.targetVisible && hud.phase == GamePhase.PLAYING,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut(),
            ) {
                TargetDamageBar(
                    label = hud.targetLabel,
                    hp = hud.targetHp,
                    maxHp = hud.targetMaxHp,
                    lastDamage = hud.targetLastDamage,
                    hitId = hud.targetHitId,
                    isWide = isWide,
                )
            }
        }
    }
}

@Composable
private fun LevelTaskProgressPill(
    level: Int,
    taskLabel: String,
    progress: Int,
    target: Int,
    isWide: Boolean,
) {
    val safeTarget = target.coerceAtLeast(1)
    val ratio = (progress.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(220),
        label = "taskFill",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .widthIn(max = if (isWide) 330.dp else 290.dp)
            .fillMaxWidth(0.80f)
            .clip(RoundedCornerShape(14.dp))
            .background(DeepIndigo.copy(alpha = 0.86f))
            .border(2.dp, SunGold.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("level_task_pill"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = SunGold,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "L$level: $taskLabel",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = WarmCream,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.40f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFill)
                    .clip(RoundedCornerShape(4.dp))
                    .background(SunGold),
            )
        }
        Text(
            text = "$progress/$safeTarget",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = SunGoldLight,
        )
    }
}

@Composable
private fun TargetDamageBar(
    label: String,
    hp: Int,
    maxHp: Int,
    lastDamage: Int,
    hitId: Int,
    isWide: Boolean,
) {
    val safeMax = maxHp.coerceAtLeast(1)
    val fraction = (hp.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f)
    var flashHit by remember { mutableStateOf(false) }

    LaunchedEffect(hitId) {
        if (hitId > 0) {
            flashHit = true
            delay(130)
            flashHit = false
        }
    }

    val liveFill by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(110),
        label = "targetLiveHp",
    )
    val ghostFill by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 480, delayMillis = 100),
        label = "targetGhostHp",
    )
    val barColor by animateColorAsState(
        targetValue = when {
            flashHit -> Color.White
            fraction > 0.55f -> EmeraldHp
            fraction > 0.25f -> SunGold
            else -> CoralBlaze
        },
        animationSpec = tween(110),
        label = "targetHpColor",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .widthIn(max = if (isWide) 320.dp else 280.dp)
            .fillMaxWidth(0.78f)
            .clip(RoundedCornerShape(14.dp))
            .background(DeepIndigo.copy(alpha = 0.88f))
            .border(
                2.dp,
                if (flashHit) SunGoldLight else CoralBlaze.copy(alpha = 0.85f),
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("target_health_bar"),
    ) {
        Icon(
            imageVector = Icons.Rounded.GpsFixed,
            contentDescription = null,
            tint = CoralBlaze,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = WarmCream,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.Black.copy(alpha = 0.42f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ghostFill.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(5.dp))
                    .background(SunGoldLight),
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(liveFill.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(5.dp))
                    .background(barColor),
            )
        }
        Text(
            text = "$hp/$safeMax",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = WarmCream,
        )
        if (lastDamage > 0) {
            Text(
                text = "-$lastDamage",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = SunGoldLight,
            )
        }
    }
}

@Composable
private fun PowerUpTimerChip(
    icon: ImageVector,
    label: String,
    fraction: Float,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DeepIndigo.copy(alpha = 0.88f))
            .border(2.dp, accent, RoundedCornerShape(12.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = WarmCream,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.2f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(accent),
            )
        }
    }
}

@Composable
fun WeaponSwitcherBar(
    activeWeapon: com.example.game.WeaponType,
    onSelectWeapon: (com.example.game.WeaponType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(DeepIndigo.copy(alpha = 0.80f))
            .border(2.5.dp, InkOutline, RoundedCornerShape(20.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val items = listOf(
            Triple(com.example.game.WeaponType.BLASTER, R.string.weapon_blaster, SunGold),
            Triple(com.example.game.WeaponType.SPREAD, R.string.weapon_spread, EmeraldHp),
            Triple(com.example.game.WeaponType.LASER, R.string.weapon_laser, SkyCyanBright),
        )
        items.forEach { (weapon, labelRes, accent) ->
            val selected = weapon == activeWeapon
            val bg by animateColorAsState(
                targetValue = if (selected) accent else Color.Transparent,
                animationSpec = tween(130),
                label = "weaponPillBg",
            )
            val label = stringResource(labelRes)
            val cd = stringResource(R.string.cd_weapon_select, label)

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 82.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .then(
                        if (selected) {
                            Modifier.border(2.dp, InkOutline, RoundedCornerShape(14.dp))
                        } else {
                            Modifier
                        },
                    )
                    .testTag("weapon_${weapon.name.lowercase()}")
                    .semantics {
                        contentDescription = cd
                        role = Role.Button
                    }
                    .clickable(onClick = { onSelectWeapon(weapon) })
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = when (weapon) {
                            com.example.game.WeaponType.BLASTER -> Icons.Rounded.Star
                            com.example.game.WeaponType.SPREAD -> Icons.Rounded.GpsFixed
                            com.example.game.WeaponType.LASER -> Icons.Rounded.Bolt
                        },
                        contentDescription = null,
                        tint = if (selected) DeepIndigo else accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (selected) DeepIndigo else WarmCream.copy(alpha = 0.88f),
                    )
                }
            }
        }
    }
}
