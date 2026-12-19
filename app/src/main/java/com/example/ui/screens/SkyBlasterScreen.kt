package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameRenderer
import com.example.game.HudState
import com.example.game.SkyBlasterViewModel
import com.example.game.WORLD_HEIGHT
import com.example.game.WeaponType
import com.example.ui.components.ArcadeActionButton
import com.example.ui.components.HoldControlButton
import com.example.ui.components.TopHudBar
import com.example.ui.components.WeaponSwitcherBar
import com.example.ui.theme.CoralBlaze
import com.example.ui.theme.CoralBlazeDark
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.InkOutline
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanBright
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldLight
import com.example.ui.theme.WarmCream

@Composable
fun SkyBlasterScreen(viewModel: SkyBlasterViewModel) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val engine = viewModel.engine
    val renderer = remember { GameRenderer() }
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Frame tick drives smooth 60–120fps Canvas redraw without recomposing HUD widgets
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    engine.step(dt)
                }
                lastNanos = now
                frameTick = now
            }
        }
    }

    // Automatically pause if user backgrounds the app during active gameplay
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.onPauseLifecycle()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Handle Android Back button cleanly across overlays
    BackHandler(enabled = hud.phase == GamePhase.PAUSED || hud.phase == GamePhase.GAME_OVER) {
        viewModel.returnToMenu()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepIndigo)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft, Key.A -> {
                        viewModel.setMoveLeft(isDown)
                        true
                    }
                    Key.DirectionRight, Key.D -> {
                        viewModel.setMoveRight(isDown)
                        true
                    }
                    Key.Spacebar, Key.Enter, Key.DirectionUp, Key.W -> {
                        if (hud.phase == GamePhase.READY && isDown) {
                            viewModel.startGame()
                        } else if (hud.phase == GamePhase.GAME_OVER && isDown) {
                            viewModel.restartGame()
                        } else {
                            viewModel.setShoot(isDown)
                        }
                        true
                    }
                    Key.P, Key.Escape -> {
                        if (isDown && (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED)) {
                            viewModel.togglePause()
                        }
                        true
                    }
                    Key.R -> {
                        if (isDown && hud.phase != GamePhase.READY) {
                            viewModel.restartGame()
                        }
                        true
                    }
                    Key.One -> {
                        if (isDown) viewModel.selectWeapon(WeaponType.BLASTER)
                        true
                    }
                    Key.Two -> {
                        if (isDown) viewModel.selectWeapon(WeaponType.SPREAD)
                        true
                    }
                    Key.Three -> {
                        if (isDown) viewModel.selectWeapon(WeaponType.LASER)
                        true
                    }
                    else -> false
                }
            },
    ) {
        val isWide = maxWidth >= 600.dp
        val controlPadSize = if (isWide) 82.dp else 72.dp
        val fireButtonSize = if (isWide) 92.dp else 82.dp
        val bottomReserveDp = if (isWide) 182.dp else 198.dp

        // Full-bleed colorful sky-island artwork backdrop
        Image(
            painter = painterResource(id = R.drawable.img_arena_bg_1797656925705),
            contentDescription = stringResource(R.string.cd_arena_bg),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric gradient scrim for crisp sprite pop & HUD legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepIndigo.copy(alpha = 0.24f),
                            Color.Transparent,
                            Color.Transparent,
                            DeepIndigo.copy(alpha = 0.34f),
                        ),
                    ),
                ),
        )

        // Live 2D Game World Canvas (also supports smooth horizontal drag on touch/mouse!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    val reservePx = with(density) { bottomReserveDp.toPx() }
                    val reserveWorld = if (size.height > 0) {
                        (reservePx / size.height) * WORLD_HEIGHT + 52f
                    } else {
                        190f
                    }
                    engine.updateViewport(
                        widthPx = size.width.toFloat(),
                        heightPx = size.height.toFloat(),
                        bottomReserveWorld = reserveWorld,
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val worldPerPx = WORLD_HEIGHT / size.height.coerceAtLeast(1)
                        engine.movePlayerByDeltaWorld(dragAmount * worldPerPx * 1.1f)
                    }
                }
                .testTag("game_canvas"),
        ) {
            // Reading frameTick triggers frame-by-frame redraws inside DrawScope
            if (frameTick >= 0L) {
                with(renderer) {
                    render(engine = engine, activeShield = hud.shieldRemaining > 0f)
                }
            }
        }

        // Top HUD bar respecting notch/status bar insets
        TopHudBar(
            hud = hud,
            onToggleMute = viewModel::toggleMute,
            onTogglePause = viewModel::togglePause,
            onRestart = viewModel::restartGame,
            isWide = isWide,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        )

        // Bottom touch / arcade controls (visible during active gameplay)
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isWide) 28.dp else 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WeaponSwitcherBar(
                    activeWeapon = hud.activeWeapon,
                    onSelectWeapon = viewModel::selectWeapon,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // Left & Right movement pads
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        HoldControlButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_move_left),
                            onHoldChanged = viewModel::setMoveLeft,
                            sizeDp = controlPadSize,
                            containerColor = DeepIndigo.copy(alpha = 0.78f),
                            pressedColor = SkyCyanBright,
                            testTag = "move_left_button",
                        )
                        HoldControlButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_move_right),
                            onHoldChanged = viewModel::setMoveRight,
                            sizeDp = controlPadSize,
                            containerColor = DeepIndigo.copy(alpha = 0.78f),
                            pressedColor = SkyCyanBright,
                            testTag = "move_right_button",
                        )
                    }

                    if (isWide) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepIndigo.copy(alpha = 0.65f),
                            modifier = Modifier
                                .padding(bottom = 14.dp)
                                .border(1.5.dp, WarmCream.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        ) {
                            Text(
                                text = stringResource(R.string.hint_controls_desktop),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmCream.copy(alpha = 0.92f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Big juicy Shoot / Fire button
                    HoldControlButton(
                        icon = Icons.Rounded.GpsFixed,
                        label = stringResource(R.string.btn_shoot),
                        contentDescription = stringResource(R.string.cd_shoot),
                        onHoldChanged = viewModel::setShoot,
                        sizeDp = fireButtonSize,
                        containerColor = CoralBlaze.copy(alpha = 0.92f),
                        pressedColor = SunGold,
                        accentLip = CoralBlazeDark,
                        iconTint = Color.White,
                        testTag = "shoot_button",
                    )
                }
            }
        }

        // Start Screen Overlay (live animated sky + floating hero behind!)
        AnimatedVisibility(
            visible = hud.phase == GamePhase.READY,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.96f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            StartOverlayCard(
                hud = hud,
                isWide = isWide,
                onStart = viewModel::startGame,
            )
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PAUSED,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            PauseOverlayCard(
                onResume = viewModel::togglePause,
                onRestart = viewModel::restartGame,
                onMenu = viewModel::returnToMenu,
            )
        }

        // Game Over Screen Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.GAME_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.90f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            GameOverOverlayCard(
                hud = hud,
                onRestart = viewModel::restartGame,
                onMenu = viewModel::returnToMenu,
            )
        }
    }
}

@Composable
private fun StartOverlayCard(
    hud: HudState,
    isWide: Boolean,
    onStart: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(WarmCream.copy(alpha = 0.92f))
            .border(4.dp, InkOutline, RoundedCornerShape(30.dp))
            .padding(horizontal = 26.dp, vertical = 28.dp),
    ) {
        // Playful emblem badge
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(CoralBlaze, SunGold)),
                )
                .border(3.5.dp, InkOutline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.GpsFixed,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.app_name).uppercase(),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp),
            color = DeepIndigo,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.title_tagline),
            style = MaterialTheme.typography.titleLarge,
            color = CoralBlaze,
            textAlign = TextAlign.Center,
        )

        if (hud.bestScore > 0) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(SunGoldLight)
                    .border(2.5.dp, InkOutline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = DeepIndigo,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.label_best)}: ${hud.bestScore}",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepIndigo,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        ArcadeActionButton(
            text = stringResource(R.string.btn_start),
            icon = Icons.Rounded.PlayArrow,
            onClick = onStart,
            containerColor = CoralBlaze,
            lipColor = CoralBlazeDark,
            testTag = "start_button",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(
                if (isWide) R.string.hint_controls_desktop else R.string.hint_controls_touch,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = DeepIndigo.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PauseOverlayCard(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(WarmCream.copy(alpha = 0.95f))
            .border(4.dp, InkOutline, RoundedCornerShape(28.dp))
            .padding(24.dp),
    ) {
        Text(
            text = stringResource(R.string.label_paused),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
            color = DeepIndigo,
        )

        Spacer(modifier = Modifier.height(4.dp))

        ArcadeActionButton(
            text = stringResource(R.string.btn_resume),
            icon = Icons.Rounded.PlayArrow,
            onClick = onResume,
            containerColor = EmeraldHp,
            lipColor = Color(0xFF168A55),
            testTag = "resume_button",
            modifier = Modifier.fillMaxWidth(),
        )

        ArcadeActionButton(
            text = stringResource(R.string.btn_restart),
            icon = Icons.Rounded.Refresh,
            onClick = onRestart,
            containerColor = SkyCyan,
            lipColor = Color(0xFF008896),
            contentColor = DeepIndigo,
            testTag = "pause_restart_button",
            modifier = Modifier.fillMaxWidth(),
        )

        ArcadeActionButton(
            text = stringResource(R.string.btn_menu),
            icon = Icons.Rounded.Home,
            onClick = onMenu,
            containerColor = DeepIndigo,
            lipColor = InkOutline,
            testTag = "pause_menu_button",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GameOverOverlayCard(
    hud: HudState,
    onRestart: () -> Unit,
    onMenu: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(WarmCream.copy(alpha = 0.95f))
            .border(4.dp, InkOutline, RoundedCornerShape(30.dp))
            .padding(horizontal = 24.dp, vertical = 26.dp),
    ) {
        if (hud.isNewBest) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(SunGold)
                    .border(2.5.dp, InkOutline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = DeepIndigo,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.label_new_best),
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepIndigo,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Text(
            text = stringResource(R.string.label_game_over),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
            color = CoralBlaze,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                icon = Icons.Rounded.Star,
                label = stringResource(R.string.stat_final_score),
                value = hud.score.toString(),
                accent = SunGold,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = Icons.Rounded.EmojiEvents,
                label = stringResource(R.string.stat_best_score),
                value = hud.bestScore.toString(),
                accent = SkyCyanBright,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                icon = Icons.Rounded.PlayArrow,
                label = stringResource(R.string.stat_level_reached),
                value = hud.level.toString(),
                accent = EmeraldHp,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = Icons.Rounded.GpsFixed,
                label = stringResource(R.string.stat_targets_hit),
                value = hud.targetsHit.toString(),
                accent = CoralBlaze,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        ArcadeActionButton(
            text = stringResource(R.string.btn_play_again),
            icon = Icons.Rounded.Refresh,
            onClick = onRestart,
            containerColor = CoralBlaze,
            lipColor = CoralBlazeDark,
            testTag = "restart_button",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        ArcadeActionButton(
            text = stringResource(R.string.btn_menu),
            icon = Icons.Rounded.Home,
            onClick = onMenu,
            containerColor = SkyCyan,
            lipColor = Color(0xFF008896),
            contentColor = DeepIndigo,
            testTag = "gameover_menu_button",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(2.5.dp, InkOutline, RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp),
            color = DeepIndigo,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DeepIndigo.copy(alpha = 0.65f),
        )
    }
}
