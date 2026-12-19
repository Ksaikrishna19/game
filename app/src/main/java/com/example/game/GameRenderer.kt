package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.BomberTeal
import com.example.ui.theme.BotPurple
import com.example.ui.theme.CoralBlaze
import com.example.ui.theme.CoralBlazeDark
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.HazardMagenta
import com.example.ui.theme.InkOutline
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanBright
import com.example.ui.theme.SpeederPink
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldLight
import com.example.ui.theme.TargetRed
import com.example.ui.theme.WarmCream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-craft cel-shaded 2D Canvas renderer for SkyBlaster.
 * Renders 3 distinct player weapons, upgraded animated targets, Golden Bonus Stars,
 * Mini-Boss Airships, glowing projectile trails, and crisp floating score popups.
 */
class GameRenderer {
    private val textFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val textStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun DrawScope.render(engine: GameEngine, activeShield: Boolean) {
        val scale = size.height / WORLD_HEIGHT
        val worldWidth = engine.worldWidth
        val worldOffsetX = (size.width - worldWidth * scale) * 0.5f

        val shakeX = if (engine.shakeIntensity > 0.2f) {
            (Random.nextFloat() - 0.5f) * engine.shakeIntensity * 2f
        } else 0f
        val shakeY = if (engine.shakeIntensity > 0.2f) {
            (Random.nextFloat() - 0.5f) * engine.shakeIntensity * 2f
        } else 0f

        withTransform({
            translate(left = worldOffsetX + shakeX * scale, top = shakeY * scale)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawClouds(engine.clouds)
            drawSubtleSkyRays(worldWidth, engine.screenTime)
            drawPowerUps(engine.powerUps, engine.screenTime)
            drawShellCasings(engine.shellCasings)
            drawBullets(engine.bullets)
            drawEnemies(engine.enemies, engine.screenTime)
            drawPlayer(engine.player, engine.screenTime, activeShield)
            drawDrainingHpBars(engine.drainingHpBars)
            drawParticles(engine.particles)
            drawFloatingTexts(engine.floatingTexts)
        }
    }

    private fun DrawScope.drawClouds(clouds: List<CloudEntity>) {
        for (c in clouds) {
            translate(left = c.x, top = c.y) {
                val r = 28f * c.scale
                val color = WarmCream.copy(alpha = c.alpha)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(-r * 1.45f, -r * 0.25f),
                    size = Size(r * 2.9f, r * 0.9f),
                    cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
                )
                drawCircle(color = color, radius = r * 0.72f, center = Offset(-r * 0.6f, -r * 0.15f))
                drawCircle(color = color, radius = r * 0.95f, center = Offset(0f, -r * 0.42f))
                drawCircle(color = color, radius = r * 0.66f, center = Offset(r * 0.72f, -r * 0.1f))
            }
        }
    }

    private fun DrawScope.drawSubtleSkyRays(worldWidth: Float, time: Float) {
        val drift = (time * 18f) % 140f
        var y = drift
        while (y < WORLD_HEIGHT) {
            val alpha = 0.045f + 0.025f * sin(y * 0.02f + time)
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(worldWidth, y - 40f),
                strokeWidth = 2f,
            )
            y += 140f
        }
    }

    private fun DrawScope.drawPlayer(player: PlayerEntity, time: Float, activeShield: Boolean) {
        val blinkAlpha = if (player.invulnTimer > 0f && ((time * 18f).toInt() % 2 == 0)) 0.48f else 1f
        val bobY = sin(player.bobPhase) * 4.5f
        val recoilY = player.recoil * 13f

        withTransform({
            translate(left = player.x, top = player.y + bobY)
            rotate(degrees = Math.toDegrees(player.tilt.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            // Hover shadow glow
            drawOval(
                color = SkyCyanBright.copy(alpha = 0.30f * blinkAlpha),
                topLeft = Offset(-48f, 26f),
                size = Size(96f, 24f),
            )

            // Twin thruster flames
            val flameLen = 20f + sin(time * 36f) * 7f
            listOf(-22f, 22f).forEach { tx ->
                val flamePath = Path().apply {
                    moveTo(tx - 8f, 24f)
                    lineTo(tx, 24f + flameLen)
                    lineTo(tx + 8f, 24f)
                    close()
                }
                drawPath(flamePath, color = SunGold.copy(alpha = blinkAlpha))
                val corePath = Path().apply {
                    moveTo(tx - 4f, 24f)
                    lineTo(tx, 24f + flameLen * 0.62f)
                    lineTo(tx + 4f, 24f)
                    close()
                }
                drawPath(corePath, color = WarmCream.copy(alpha = blinkAlpha))
            }

            // Sleek hovering sky-platform
            drawRoundRect(
                color = DeepIndigo.copy(alpha = blinkAlpha),
                topLeft = Offset(-44f, 11f),
                size = Size(88f, 16f),
                cornerRadius = CornerRadius(8f, 8f),
            )
            drawRoundRect(
                color = SkyCyan.copy(alpha = blinkAlpha),
                topLeft = Offset(-38f, 14f),
                size = Size(76f, 8f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            drawRoundRect(
                color = InkOutline.copy(alpha = blinkAlpha),
                topLeft = Offset(-44f, 11f),
                size = Size(88f, 16f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 3.5f),
            )

            // Pilot body
            val bodyColor = if (player.hitFlash > 0.2f) Color.White else CoralBlaze
            drawRoundRect(
                color = bodyColor.copy(alpha = blinkAlpha),
                topLeft = Offset(-22f, -14f),
                size = Size(44f, 30f),
                cornerRadius = CornerRadius(12f, 12f),
            )
            drawRoundRect(
                color = InkOutline.copy(alpha = blinkAlpha),
                topLeft = Offset(-22f, -14f),
                size = Size(44f, 30f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3.5f),
            )
            drawRoundRect(
                color = SunGold.copy(alpha = blinkAlpha),
                topLeft = Offset(-10f, -4f),
                size = Size(20f, 10f),
                cornerRadius = CornerRadius(4f, 4f),
            )

            // Hero helmet
            drawCircle(
                color = (if (player.hitFlash > 0.2f) Color.White else WarmCream).copy(alpha = blinkAlpha),
                radius = 20f,
                center = Offset(0f, -24f),
            )
            drawCircle(
                color = InkOutline.copy(alpha = blinkAlpha),
                radius = 20f,
                center = Offset(0f, -24f),
                style = Stroke(width = 3.5f),
            )
            drawRoundRect(
                color = DeepIndigo.copy(alpha = blinkAlpha),
                topLeft = Offset(-13f, -31f),
                size = Size(26f, 13f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = SkyCyanBright.copy(alpha = blinkAlpha),
                topLeft = Offset(-10f, -29f),
                size = Size(14f, 5f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawRoundRect(
                color = CoralBlazeDark.copy(alpha = blinkAlpha),
                topLeft = Offset(-4f, -48f),
                size = Size(8f, 10f),
                cornerRadius = CornerRadius(3f, 3f),
            )

            // Upgraded weapon turret drawn dynamically per active weapon!
            translate(left = 0f, top = recoilY) {
                when (player.weapon) {
                    WeaponType.BLASTER -> drawBlasterWeapon(player.muzzleFlash, blinkAlpha)
                    WeaponType.SPREAD -> drawSpreadWeapon(player.muzzleFlash, blinkAlpha)
                    WeaponType.LASER -> drawLaserWeapon(player.muzzleFlash, blinkAlpha, time)
                }
            }

            // Shimmering Shield Bubble
            if (activeShield) {
                val pulse = 58f + sin(time * 9f) * 3f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SkyCyanBright.copy(alpha = 0.08f),
                            SkyCyanBright.copy(alpha = 0.28f),
                            SkyCyan.copy(alpha = 0.55f),
                        ),
                        center = Offset(0f, -8f),
                        radius = pulse,
                    ),
                    radius = pulse,
                    center = Offset(0f, -8f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = pulse,
                    center = Offset(0f, -8f),
                    style = Stroke(width = 3f),
                )
            }
        }
    }

    private fun DrawScope.drawBlasterWeapon(muzzleFlash: Float, alpha: Float) {
        // Side stabilizers
        drawRoundRect(DeepIndigo.copy(alpha), Offset(-18f, -42f), Size(36f, 16f), CornerRadius(5f, 5f))
        drawRoundRect(InkOutline.copy(alpha), Offset(-18f, -42f), Size(36f, 16f), CornerRadius(5f, 5f), style = Stroke(2.8f))

        // Twin chunky barrels
        listOf(-11f, 3f).forEach { bx ->
            drawRoundRect(SunGold.copy(alpha), Offset(bx, -62f), Size(8f, 30f), CornerRadius(4f, 4f))
            drawRoundRect(InkOutline.copy(alpha), Offset(bx, -62f), Size(8f, 30f), CornerRadius(4f, 4f), style = Stroke(2.6f))
        }
        // Central coral collar
        drawRoundRect(CoralBlaze.copy(alpha), Offset(-14f, -48f), Size(28f, 15f), CornerRadius(5f, 5f))
        drawRoundRect(SkyCyanBright.copy(alpha), Offset(-8f, -44f), Size(16f, 6f), CornerRadius(3f, 3f))
        drawRoundRect(InkOutline.copy(alpha), Offset(-14f, -48f), Size(28f, 15f), CornerRadius(5f, 5f), style = Stroke(3f))

        if (muzzleFlash > 0.05f) {
            val fScale = 0.65f + muzzleFlash * 0.9f
            drawStarBurst(Offset(0f, -68f), 28f * fScale, 10f * fScale, 6, SunGoldLight.copy(alpha = muzzleFlash.coerceIn(0f, 1f)))
            drawCircle(Color.White.copy(alpha = muzzleFlash.coerceIn(0f, 1f)), 11f * fScale, Offset(0f, -68f))
        }
    }

    private fun DrawScope.drawSpreadWeapon(muzzleFlash: Float, alpha: Float) {
        // Wide triple-nozzle fan cannon
        val leftNozzle = Path().apply {
            moveTo(-10f, -38f)
            lineTo(-24f, -56f)
            lineTo(-15f, -61f)
            lineTo(-3f, -40f)
            close()
        }
        val rightNozzle = Path().apply {
            moveTo(10f, -38f)
            lineTo(24f, -56f)
            lineTo(15f, -61f)
            lineTo(3f, -40f)
            close()
        }
        drawPath(leftNozzle, color = EmeraldHp.copy(alpha))
        drawPath(leftNozzle, color = InkOutline.copy(alpha), style = Stroke(2.8f))
        drawPath(rightNozzle, color = EmeraldHp.copy(alpha))
        drawPath(rightNozzle, color = InkOutline.copy(alpha), style = Stroke(2.8f))

        // Center thick nozzle
        drawRoundRect(EmeraldHp.copy(alpha), Offset(-9f, -62f), Size(18f, 30f), CornerRadius(5f, 5f))
        drawRoundRect(InkOutline.copy(alpha), Offset(-9f, -62f), Size(18f, 30f), CornerRadius(5f, 5f), style = Stroke(3f))

        // Heavy armored grip collar
        drawRoundRect(DeepIndigo.copy(alpha), Offset(-19f, -44f), Size(38f, 15f), CornerRadius(6f, 6f))
        drawRoundRect(SunGoldLight.copy(alpha), Offset(-12f, -40f), Size(24f, 6f), CornerRadius(3f, 3f))
        drawRoundRect(InkOutline.copy(alpha), Offset(-19f, -44f), Size(38f, 15f), CornerRadius(6f, 6f), style = Stroke(3f))

        if (muzzleFlash > 0.05f) {
            val fScale = 0.7f + muzzleFlash * 0.9f
            drawStarBurst(Offset(0f, -67f), 32f * fScale, 12f * fScale, 7, EmeraldHp.copy(alpha = muzzleFlash.coerceIn(0f, 1f)))
            drawCircle(Color.White.copy(alpha = muzzleFlash.coerceIn(0f, 1f)), 10f * fScale, Offset(0f, -67f))
        }
    }

    private fun DrawScope.drawLaserWeapon(muzzleFlash: Float, alpha: Float, time: Float) {
        val pulse = 0.75f + 0.25f * sin(time * 24f)
        // Long sleek rail prongs
        drawRoundRect(DeepIndigo.copy(alpha), Offset(-12f, -72f), Size(6f, 44f), CornerRadius(3f, 3f))
        drawRoundRect(DeepIndigo.copy(alpha), Offset(6f, -72f), Size(6f, 44f), CornerRadius(3f, 3f))
        // Glowing plasma core strip running down the rails
        drawRoundRect(SkyCyanBright.copy(alpha = alpha * pulse), Offset(-4.5f, -70f), Size(9f, 40f), CornerRadius(4f, 4f))
        drawRoundRect(Color.White.copy(alpha), Offset(-2f, -68f), Size(4f, 34f), CornerRadius(2f, 2f))

        // Coil rings
        listOf(-60f, -48f).forEach { ry ->
            drawRoundRect(CoralBlaze.copy(alpha), Offset(-14f, ry), Size(28f, 6.5f), CornerRadius(3f, 3f))
            drawRoundRect(InkOutline.copy(alpha), Offset(-14f, ry), Size(28f, 6.5f), CornerRadius(3f, 3f), style = Stroke(2.2f))
        }

        if (muzzleFlash > 0.05f) {
            val fScale = 0.7f + muzzleFlash * 1.1f
            drawOval(SkyCyanBright.copy(alpha = muzzleFlash.coerceIn(0f, 1f)), Offset(-18f * fScale, -92f * fScale + 12f), Size(36f * fScale, 46f * fScale))
            drawCircle(Color.White.copy(alpha = muzzleFlash.coerceIn(0f, 1f)), 12f * fScale, Offset(0f, -76f))
        }
    }

    private fun DrawScope.drawEnemies(enemies: List<EnemyEntity>, time: Float) {
        for (e in enemies) {
            val isFlash = e.hitFlash > 0.15f
            withTransform({
                translate(left = e.x, top = e.y)
                rotate(degrees = Math.toDegrees(e.tilt.toDouble()).toFloat(), pivot = Offset.Zero)
            }) {
                when (e.kind) {
                    EnemyKind.TARGET_RING -> drawTargetRingEnemy(e.radius, time, isFlash, e.hitSpin)
                    EnemyKind.DRONE -> drawDroneEnemy(e.radius, time, isFlash, e.hp > 1)
                    EnemyKind.SPEEDER -> drawSpeederEnemy(e.radius, time, isFlash)
                    EnemyKind.BOMBER -> drawBomberEnemy(e.radius, time, isFlash, e.chargeRatio)
                    EnemyKind.GOLDEN_TARGET -> drawGoldenTarget(e.radius, time, isFlash)
                    EnemyKind.BOSS_TARGET -> drawBossTarget(e.radius, time, isFlash, e.chargeRatio)
                }
            }

            // Upgraded dual-layer HP bar with trailing damage-drain ghost bar
            if (e.maxHp > 1 && (e.hp < e.maxHp || e.displayHp > e.hp + 0.05f || e.kind == EnemyKind.BOMBER || e.kind == EnemyKind.BOSS_TARGET)) {
                val barW = if (e.kind == EnemyKind.BOSS_TARGET) e.radius * 1.95f else e.radius * 1.52f
                val barH = if (e.kind == EnemyKind.BOSS_TARGET) 14f else 10f
                val left = e.x - barW * 0.5f
                val top = e.y - e.radius - (if (e.kind == EnemyKind.BOSS_TARGET) 26f else 19f)

                drawRoundRect(
                    color = InkOutline,
                    topLeft = Offset(left - 2.5f, top - 2.5f),
                    size = Size(barW + 5f, barH + 5f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                    color = DeepIndigo.copy(alpha = 0.85f),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4f, 4f),
                )

                // Trailing white/gold damage chunk showing exactly what our weapon knocked off
                val ghostRatio = (e.displayHp / e.maxHp.toFloat()).coerceIn(0f, 1f)
                if (ghostRatio > 0f) {
                    drawRoundRect(
                        color = SunGoldLight,
                        topLeft = Offset(left, top),
                        size = Size(barW * ghostRatio, barH),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }

                // Live remaining HP fill
                val ratio = (e.hp.toFloat() / e.maxHp.toFloat()).coerceIn(0f, 1f)
                val hpColor = when {
                    e.hitFlash > 0.35f -> Color.White
                    ratio > 0.55f -> EmeraldHp
                    ratio > 0.28f -> SunGold
                    else -> CoralBlaze
                }
                if (ratio > 0f) {
                    drawRoundRect(
                        color = hpColor,
                        topLeft = Offset(left, top),
                        size = Size(barW * ratio, barH),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }

                // Exact HP readout on Bomber, Boss, or damaged multi-HP enemies
                if (e.kind == EnemyKind.BOMBER || e.kind == EnemyKind.BOSS_TARGET || e.hp < e.maxHp) {
                    val hpLabel = "${e.hp}/${e.maxHp}"
                    val labelSize = if (e.kind == EnemyKind.BOSS_TARGET) 19f else 15f
                    textStrokePaint.textSize = labelSize
                    textStrokePaint.strokeWidth = 4.5f
                    textStrokePaint.color = InkOutline.toArgb()
                    textStrokePaint.alpha = 255
                    textFillPaint.textSize = labelSize
                    textFillPaint.color = WarmCream.toArgb()
                    textFillPaint.alpha = 255
                    drawContext.canvas.nativeCanvas.drawText(hpLabel, e.x, top - 5f, textStrokePaint)
                    drawContext.canvas.nativeCanvas.drawText(hpLabel, e.x, top - 5f, textFillPaint)
                }
            }
        }
    }

    private fun DrawScope.drawTargetRingEnemy(r: Float, time: Float, flash: Boolean, hitSpin: Float) {
        val wingFlap = sin(time * 12f) * 9f
        listOf(-1f, 1f).forEach { side ->
            val wingPath = Path().apply {
                moveTo(side * r * 0.72f, -6f)
                lineTo(side * (r + 21f), -16f + wingFlap)
                lineTo(side * (r + 12f), 9f + wingFlap * 0.5f)
                close()
            }
            drawPath(wingPath, color = if (flash) Color.White else WarmCream)
            drawPath(wingPath, color = InkOutline, style = Stroke(width = 3f))
        }

        // Subtle outer rotating targeting halo
        rotate(degrees = time * 42f + hitSpin * 80f, pivot = Offset.Zero) {
            drawCircle(
                color = SunGoldLight.copy(alpha = 0.65f),
                radius = r + 7f,
                style = Stroke(width = 2.5f),
            )
            listOf(0f, 90f, 180f, 270f).forEach { deg ->
                rotate(degrees = deg, pivot = Offset.Zero) {
                    drawRoundRect(SunGoldLight, Offset(-3f, -r - 12f), Size(6f, 8f), CornerRadius(2f, 2f))
                }
            }
        }

        // Glossy concentric bullseye target
        drawCircle(color = if (flash) Color.White else TargetRed, radius = r)
        drawCircle(color = InkOutline, radius = r, style = Stroke(width = 4f))
        drawCircle(color = if (flash) Color.White else WarmCream, radius = r * 0.73f)
        drawCircle(color = if (flash) Color.White else TargetRed, radius = r * 0.48f)
        drawCircle(color = if (flash) Color.White else SunGold, radius = r * 0.25f)
        // Gloss highlight arc
        drawCircle(color = Color.White.copy(alpha = 0.45f), radius = r * 0.14f, center = Offset(-r * 0.26f, -r * 0.26f))
    }

    private fun DrawScope.drawDroneEnemy(r: Float, time: Float, flash: Boolean, armored: Boolean) {
        if (armored) {
            // Visible energy armor halo when Drone has extra HP
            rotate(degrees = -time * 55f, pivot = Offset.Zero) {
                drawCircle(
                    color = SkyCyanBright.copy(alpha = 0.45f),
                    radius = r + 10f,
                    style = Stroke(width = 4f),
                )
            }
        }

        val antSway = sin(time * 8f) * 6f
        drawLine(InkOutline, Offset(0f, -r * 0.75f), Offset(antSway, -r - 12f), strokeWidth = 4f)
        drawCircle(color = SunGold, radius = 6.5f, center = Offset(antSway, -r - 12f))
        drawCircle(color = InkOutline, radius = 6.5f, center = Offset(antSway, -r - 12f), style = Stroke(2.5f))

        listOf(-r * 0.92f, r * 0.92f).forEach { sx ->
            drawRoundRect(DeepIndigo, Offset(sx - 6f, -8f), Size(12f, 22f), CornerRadius(4f, 4f))
            drawCircle(SkyCyanBright, 4.5f, Offset(sx, 16f))
        }

        drawRoundRect(
            color = if (flash) Color.White else BotPurple,
            topLeft = Offset(-r * 0.88f, -r * 0.78f),
            size = Size(r * 1.76f, r * 1.56f),
            cornerRadius = CornerRadius(r * 0.55f, r * 0.55f),
        )
        drawRoundRect(
            color = InkOutline,
            topLeft = Offset(-r * 0.88f, -r * 0.78f),
            size = Size(r * 1.76f, r * 1.56f),
            cornerRadius = CornerRadius(r * 0.55f, r * 0.55f),
            style = Stroke(width = 3.8f),
        )

        drawRoundRect(DeepIndigo, Offset(-r * 0.62f, -r * 0.25f), Size(r * 1.24f, r * 0.52f), CornerRadius(8f, 8f))
        val eyeColor = if (flash) CoralBlaze else SunGoldLight
        drawCircle(eyeColor, 6f, Offset(-r * 0.26f, 0f))
        drawCircle(eyeColor, 6f, Offset(r * 0.26f, 0f))
    }

    private fun DrawScope.drawSpeederEnemy(r: Float, time: Float, flash: Boolean) {
        val flameH = 22f + sin(time * 36f) * 8f
        val flame = Path().apply {
            moveTo(-8f, -r * 0.85f)
            lineTo(0f, -r * 0.85f - flameH)
            lineTo(8f, -r * 0.85f)
            close()
        }
        drawPath(flame, color = SunGoldLight)

        val hull = Path().apply {
            moveTo(0f, r * 1.18f)
            lineTo(r * 0.98f, -r * 0.66f)
            lineTo(r * 0.26f, -r * 0.36f)
            lineTo(0f, -r * 0.90f)
            lineTo(-r * 0.26f, -r * 0.36f)
            lineTo(-r * 0.98f, -r * 0.66f)
            close()
        }
        drawPath(hull, color = if (flash) Color.White else SpeederPink)
        drawPath(hull, color = InkOutline, style = Stroke(width = 3.5f))
        drawOval(WarmCream, Offset(-6.5f, -r * 0.16f), Size(13f, r * 0.72f))
    }

    private fun DrawScope.drawBomberEnemy(r: Float, time: Float, flash: Boolean, chargeRatio: Float) {
        // Saucer wings
        drawOval(
            color = if (flash) Color.White else BomberTeal,
            topLeft = Offset(-r * 1.14f, -r * 0.44f),
            size = Size(r * 2.28f, r * 0.98f),
        )
        drawOval(
            color = InkOutline,
            topLeft = Offset(-r * 1.14f, -r * 0.44f),
            size = Size(r * 2.28f, r * 0.98f),
            style = Stroke(width = 4.2f),
        )

        // Upper dome
        drawCircle(if (flash) Color.White else SunGold, r * 0.52f, Offset(0f, -r * 0.22f))
        drawCircle(InkOutline, r * 0.52f, Offset(0f, -r * 0.22f), style = Stroke(3.8f))
        drawCircle(SkyCyanBright.copy(alpha = 0.88f), r * 0.20f, Offset(-r * 0.14f, -r * 0.34f))

        // Warning lights
        val pulse = 0.6f + 0.4f * sin(time * 10f)
        listOf(-r * 0.64f, r * 0.64f).forEach { lx ->
            drawCircle(HazardMagenta.copy(alpha = pulse), 7.5f, Offset(lx, r * 0.16f))
            drawCircle(WarmCream, 3f, Offset(lx, r * 0.16f))
        }

        // Visible pulsing charge-up orb telegraph before firing!
        if (chargeRatio > 0.08f) {
            val cr = 6f + chargeRatio * 14f
            drawCircle(HazardMagenta.copy(alpha = 0.38f + chargeRatio * 0.4f), cr * 1.4f, Offset(0f, r * 0.62f))
            drawCircle(HazardMagenta, cr, Offset(0f, r * 0.62f))
            drawCircle(WarmCream, cr * 0.48f, Offset(0f, r * 0.62f))
        }
    }

    private fun DrawScope.drawGoldenTarget(r: Float, time: Float, flash: Boolean) {
        // Radiant halo
        drawCircle(
            brush = Brush.radialGradient(
                listOf(SunGoldLight.copy(alpha = 0.55f), Color.Transparent),
                center = Offset.Zero,
                radius = r * 1.8f,
            ),
            radius = r * 1.8f,
        )
        rotate(degrees = time * 85f, pivot = Offset.Zero) {
            drawStarBurst(
                center = Offset.Zero,
                outerRadius = r * 1.12f,
                innerRadius = r * 0.58f,
                points = 8,
                color = if (flash) Color.White else SunGold,
            )
            drawStarBurst(
                center = Offset.Zero,
                outerRadius = r * 0.72f,
                innerRadius = r * 0.36f,
                points = 8,
                color = WarmCream,
            )
        }
        drawCircle(color = InkOutline, radius = r * 0.36f, style = Stroke(3.2f))
        drawCircle(color = CoralBlaze, radius = r * 0.24f)
    }

    private fun DrawScope.drawBossTarget(r: Float, time: Float, flash: Boolean, chargeRatio: Float) {
        // Massive armored side wing cannons
        listOf(-r * 0.96f, r * 0.96f).forEach { wx ->
            drawRoundRect(
                color = if (flash) Color.White else DeepIndigo,
                topLeft = Offset(wx - 16f, -12f),
                size = Size(32f, 52f),
                cornerRadius = CornerRadius(10f, 10f),
            )
            drawRoundRect(InkOutline, Offset(wx - 16f, -12f), Size(32f, 52f), CornerRadius(10f, 10f), style = Stroke(4f))
            if (chargeRatio > 0.1f) {
                val cr = 6f + chargeRatio * 13f
                drawCircle(HazardMagenta.copy(alpha = 0.5f), cr * 1.45f, Offset(wx, 44f))
                drawCircle(WarmCream, cr * 0.55f, Offset(wx, 44f))
            }
        }

        // Main Dreadnought Hull
        drawOval(
            color = if (flash) Color.White else CoralBlaze,
            topLeft = Offset(-r * 1.05f, -r * 0.56f),
            size = Size(r * 2.1f, r * 1.15f),
        )
        drawOval(
            color = InkOutline,
            topLeft = Offset(-r * 1.05f, -r * 0.56f),
            size = Size(r * 2.1f, r * 1.15f),
            style = Stroke(width = 5f),
        )

        // Gold armored belt
        drawRoundRect(SunGold, Offset(-r * 0.85f, -10f), Size(r * 1.7f, 22f), CornerRadius(10f, 10f))
        drawRoundRect(InkOutline, Offset(-r * 0.85f, -10f), Size(r * 1.7f, 22f), CornerRadius(10f, 10f), style = Stroke(3.5f))

        // Rotating Energy Core Dome
        rotate(degrees = time * 60f, pivot = Offset(0f, -r * 0.12f)) {
            drawStarBurst(Offset(0f, -r * 0.12f), r * 0.48f, r * 0.30f, 6, SkyCyanBright)
        }
        drawCircle(if (flash) Color.White else WarmCream, r * 0.24f, Offset(0f, -r * 0.12f))
        drawCircle(InkOutline, r * 0.24f, Offset(0f, -r * 0.12f), style = Stroke(3.5f))
    }

    private fun DrawScope.drawBullets(bullets: List<BulletEntity>) {
        for (b in bullets) {
            if (b.fromEnemy) {
                val glow = b.radius * (1.45f + 0.2f * sin(b.pulsePhase))
                drawCircle(HazardMagenta.copy(alpha = 0.36f), glow, Offset(b.x, b.y))
                drawCircle(HazardMagenta, b.radius, Offset(b.x, b.y))
                drawCircle(WarmCream, b.radius * 0.46f, Offset(b.x, b.y))
            } else {
                val angleDeg = Math.toDegrees(atan2(b.vx.toDouble(), (-b.vy).toDouble())).toFloat()
                withTransform({
                    translate(left = b.x, top = b.y)
                    rotate(degrees = angleDeg, pivot = Offset.Zero)
                }) {
                    when (b.weaponType) {
                        WeaponType.BLASTER -> {
                            drawOval(SunGoldLight.copy(alpha = 0.42f), Offset(-b.radius * 1.5f, -b.length * 0.65f), Size(b.radius * 3f, b.length * 1.4f))
                            drawRoundRect(InkOutline, Offset(-b.radius * 0.85f, -b.length * 0.5f), Size(b.radius * 1.7f, b.length), CornerRadius(b.radius, b.radius))
                            drawRoundRect(SunGold, Offset(-b.radius * 0.6f, -b.length * 0.44f), Size(b.radius * 1.2f, b.length * 0.88f), CornerRadius(b.radius, b.radius))
                            drawRoundRect(Color.White, Offset(-b.radius * 0.28f, -b.length * 0.34f), Size(b.radius * 0.56f, b.length * 0.56f), CornerRadius(b.radius * 0.4f, b.radius * 0.4f))
                        }
                        WeaponType.SPREAD -> {
                            drawCircle(EmeraldHp.copy(alpha = 0.40f), b.radius * 1.55f)
                            drawCircle(InkOutline, b.radius * 1.05f)
                            drawCircle(EmeraldHp, b.radius * 0.82f)
                            drawCircle(Color.White, b.radius * 0.38f, Offset(-2f, -2f))
                        }
                        WeaponType.LASER -> {
                            // Long piercing electric-cyan rail beam!
                            drawRoundRect(SkyCyanBright.copy(alpha = 0.46f), Offset(-b.radius * 1.75f, -b.length * 0.65f), Size(b.radius * 3.5f, b.length * 1.35f), CornerRadius(b.radius * 1.2f, b.radius * 1.2f))
                            drawRoundRect(SkyCyan, Offset(-b.radius * 0.9f, -b.length * 0.55f), Size(b.radius * 1.8f, b.length * 1.1f), CornerRadius(b.radius, b.radius))
                            drawRoundRect(Color.White, Offset(-b.radius * 0.38f, -b.length * 0.48f), Size(b.radius * 0.76f, b.length * 0.96f), CornerRadius(b.radius * 0.5f, b.radius * 0.5f))
                        }
                    }
                }
            }
        }
    }

    private fun DrawScope.drawPowerUps(powerUps: List<PowerUpEntity>, time: Float) {
        for (p in powerUps) {
            val scale = 1f + 0.08f * sin(time * 8f + p.bobPhase)
            val r = p.radius * scale
            val mainColor = when (p.kind) {
                PowerUpKind.HEALTH -> EmeraldHp
                PowerUpKind.RAPID_FIRE -> SunGold
                PowerUpKind.SHIELD -> SkyCyanBright
            }

            translate(left = p.x, top = p.y) {
                drawCircle(mainColor.copy(alpha = 0.34f), r * 1.38f)
                drawCircle(mainColor, r)
                drawCircle(InkOutline, r, style = Stroke(width = 3.5f))
                drawCircle(Color.White.copy(alpha = 0.35f), r * 0.42f, Offset(-r * 0.24f, -r * 0.24f))

                when (p.kind) {
                    PowerUpKind.HEALTH -> {
                        drawRoundRect(Color.White, Offset(-4.5f, -12f), Size(9f, 24f), CornerRadius(3f, 3f))
                        drawRoundRect(Color.White, Offset(-12f, -4.5f), Size(24f, 9f), CornerRadius(3f, 3f))
                    }
                    PowerUpKind.RAPID_FIRE -> {
                        val bolt = Path().apply {
                            moveTo(2f, -13f)
                            lineTo(-8f, 2f)
                            lineTo(0f, 2f)
                            lineTo(-3f, 13f)
                            lineTo(9f, -2f)
                            lineTo(1f, -2f)
                            close()
                        }
                        drawPath(bolt, color = DeepIndigo)
                    }
                    PowerUpKind.SHIELD -> {
                        val shield = Path().apply {
                            moveTo(0f, -13f)
                            lineTo(11f, -7f)
                            lineTo(9f, 4f)
                            lineTo(0f, 13f)
                            lineTo(-9f, 4f)
                            lineTo(-11f, -7f)
                            close()
                        }
                        drawPath(shield, color = Color.White)
                        drawPath(shield, color = DeepIndigo, style = Stroke(width = 2.5f))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawShellCasings(shells: List<ShellCasingEntity>) {
        for (s in shells) {
            val alpha = (s.life / 0.85f).coerceIn(0f, 1f)
            withTransform({
                translate(left = s.x, top = s.y)
                rotate(degrees = Math.toDegrees(s.rotation.toDouble()).toFloat(), pivot = Offset.Zero)
            }) {
                drawRoundRect(SunGold.copy(alpha = alpha), Offset(-5f, -2.5f), Size(10f, 5f), CornerRadius(2f, 2f))
            }
        }
    }

    private fun DrawScope.drawDrainingHpBars(bars: List<DrainingHpBar>) {
        for (bar in bars) {
            val t = (bar.life / bar.maxLife).coerceIn(0f, 1f)
            val left = bar.x - bar.width * 0.5f
            val top = bar.y
            drawRoundRect(
                color = InkOutline.copy(alpha = t),
                topLeft = Offset(left - 2.5f, top - 2.5f),
                size = Size(bar.width + 5f, bar.height + 5f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = DeepIndigo.copy(alpha = t * 0.85f),
                topLeft = Offset(left, top),
                size = Size(bar.width, bar.height),
                cornerRadius = CornerRadius(4f, 4f),
            )
            val drainRatio = (bar.startRatio * t).coerceIn(0f, 1f)
            if (drainRatio > 0f) {
                drawRoundRect(
                    color = if (t > 0.65f) Color.White.copy(alpha = t) else CoralBlaze.copy(alpha = t),
                    topLeft = Offset(left, top),
                    size = Size(bar.width * drainRatio, bar.height),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }
        }
    }

    private fun DrawScope.drawParticles(particles: List<ParticleEntity>) {
        for (p in particles) {
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            if (p.isRing) {
                val radius = p.radius * (1f - t * 0.65f)
                drawCircle(p.color.copy(alpha = t * 0.9f), radius, Offset(p.x, p.y), style = Stroke(width = 8f * t + 2f))
            } else if (p.isStar) {
                rotate(degrees = Math.toDegrees(p.rotation.toDouble()).toFloat(), pivot = Offset(p.x, p.y)) {
                    drawStarBurst(
                        center = Offset(p.x, p.y),
                        outerRadius = p.radius * (0.4f + t * 0.9f),
                        innerRadius = p.radius * 0.36f * (0.4f + t * 0.9f),
                        points = 4,
                        color = p.color.copy(alpha = t),
                    )
                }
            } else {
                drawCircle(p.color.copy(alpha = t), p.radius * (0.35f + t * 0.75f), Offset(p.x, p.y))
            }
        }
    }

    private fun DrawScope.drawFloatingTexts(texts: List<FloatingTextEntity>) {
        val canvas = drawContext.canvas.nativeCanvas
        for (ft in texts) {
            val t = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            val alpha = (t * 255f).toInt().coerceIn(0, 255)
            val textSizePx = 28f * ft.scale * (0.9f + (1f - t) * 0.25f)

            textStrokePaint.textSize = textSizePx
            textStrokePaint.strokeWidth = 7f
            textStrokePaint.color = InkOutline.copy(alpha = t).toArgb()
            textStrokePaint.alpha = alpha

            textFillPaint.textSize = textSizePx
            textFillPaint.color = ft.color.toArgb()
            textFillPaint.alpha = alpha

            canvas.drawText(ft.text, ft.x, ft.y, textStrokePaint)
            canvas.drawText(ft.text, ft.x, ft.y, textFillPaint)
        }
    }

    private fun DrawScope.drawStarBurst(
        center: Offset,
        outerRadius: Float,
        innerRadius: Float,
        points: Int,
        color: Color,
    ) {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val angle = (i * Math.PI / points) - Math.PI / 2.0
            val r = if (i % 2 == 0) outerRadius else innerRadius
            val x = center.x + (cos(angle) * r).toFloat()
            val y = center.y + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color)
    }
}
