package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoralBlaze
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.HazardMagenta
import com.example.ui.theme.SkyCyanBright
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldLight
import com.example.ui.theme.TargetRed
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val soundEffects: SoundEffects,
    private var bestScore: Int = 0,
    private val onBestScoreChanged: (Int) -> Unit = {},
) {
    private val _hudState = MutableStateFlow(
        HudState(bestScore = bestScore, isMuted = soundEffects.isMuted),
    )
    val hudState: StateFlow<HudState> = _hudState.asStateFlow()

    var worldWidth: Float = DEFAULT_WORLD_WIDTH
        private set

    var playerBottomOffset: Float = 185f
        private set

    val player = PlayerEntity(x = DEFAULT_WORLD_WIDTH / 2f, y = WORLD_HEIGHT - 185f)
    val bullets = ArrayList<BulletEntity>(96)
    val enemies = ArrayList<EnemyEntity>(32)
    val particles = ArrayList<ParticleEntity>(180)
    val shellCasings = ArrayList<ShellCasingEntity>(32)
    val powerUps = ArrayList<PowerUpEntity>(8)
    val floatingTexts = ArrayList<FloatingTextEntity>(28)
    val drainingHpBars = ArrayList<DrainingHpBar>(20)
    val clouds = ArrayList<CloudEntity>(10)

    var shakeIntensity: Float = 0f
        private set

    var screenTime: Float = 0f
        private set

    var moveLeftHeld: Boolean = false
    var moveRightHeld: Boolean = false
    var shootHeld: Boolean = false

    private var phase: GamePhase = GamePhase.READY
    private var score: Int = 0
    private var isNewBest: Boolean = false
    private var health: Int = MAX_HEALTH
    private var wave: Int = 1
    private var level: Int = 1
    private var currentTask: LevelTask = buildTaskForLevel(1, 0)
    private var taskProgress: Int = 0
    private var levelUpId: Int = 0
    private var levelUpBannerTimer: Float = 0f
    private var combo: Int = 1
    private var comboTimer: Float = 0f
    private var targetsHit: Int = 0
    private var activeWeapon: WeaponType = WeaponType.BLASTER
    private var rapidFireTimer: Float = 0f
    private var shieldTimer: Float = 0f
    private var spawnTimer: Float = 0.6f
    private var goldenTargetTimer: Float = 14f
    private var lastBossWave: Int = 0
    private var nextEnemyId: Long = 1L
    private var lastScoreGainId: Int = 0
    private var lastDamageId: Int = 0
    private var targetVisible: Boolean = false
    private var targetLabel: String = ""
    private var targetHp: Int = 0
    private var targetMaxHp: Int = 1
    private var targetLastDamage: Int = 0
    private var targetHitId: Int = 0
    private var targetBarTimer: Float = 0f
    private var attractFireTimer: Float = 1.4f
    private var hudDirty: Boolean = true

    init {
        seedClouds()
        seedAttractTargets()
    }

    fun updateViewport(widthPx: Float, heightPx: Float, bottomReserveWorld: Float) {
        if (widthPx <= 0f || heightPx <= 0f) return
        val ratio = (widthPx / heightPx).coerceIn(0.45f, 1.85f)
        val newWorldWidth = (WORLD_HEIGHT * ratio).coerceIn(480f, 1650f)
        val oldWidth = worldWidth
        if (abs(newWorldWidth - oldWidth) > 1f) {
            val scale = newWorldWidth / oldWidth
            player.x = (player.x * scale).coerceIn(48f, newWorldWidth - 48f)
            enemies.forEach {
                it.x = (it.x * scale).coerceIn(40f, newWorldWidth - 40f)
                it.baseX = (it.baseX * scale).coerceIn(40f, newWorldWidth - 40f)
            }
            clouds.forEach { it.x *= scale }
            worldWidth = newWorldWidth
        }
        playerBottomOffset = bottomReserveWorld.coerceIn(105f, 290f)
        player.y = WORLD_HEIGHT - playerBottomOffset
    }

    fun selectWeapon(weapon: WeaponType) {
        if (activeWeapon == weapon) return
        activeWeapon = weapon
        player.weapon = weapon
        player.fireCooldown = player.fireCooldown.coerceAtMost(0.06f)
        soundEffects.playWeaponSwitch()
        spawnRing(player.x, player.y - 36f, weaponAccentColor(weapon), 52f)
        hudDirty = true
    }

    fun startNewGame() {
        soundEffects.playStart()
        clearPlayfield()
        phase = GamePhase.PLAYING
        score = 0
        isNewBest = false
        health = MAX_HEALTH
        wave = 1
        level = 1
        currentTask = buildTaskForLevel(1, 0)
        taskProgress = 0
        levelUpBannerTimer = 0f
        combo = 1
        comboTimer = 0f
        targetsHit = 0
        lastBossWave = 0
        rapidFireTimer = 0f
        shieldTimer = 0f
        spawnTimer = 0.45f
        goldenTargetTimer = 11f
        shakeIntensity = 0f
        targetVisible = false
        targetBarTimer = 0f
        targetHp = 0
        targetMaxHp = 1
        targetLastDamage = 0
        moveLeftHeld = false
        moveRightHeld = false
        shootHeld = false
        player.x = worldWidth / 2f
        player.y = WORLD_HEIGHT - playerBottomOffset
        player.vx = 0f
        player.recoil = 0f
        player.muzzleFlash = 0f
        player.hitFlash = 0f
        player.invulnTimer = 0f
        player.fireCooldown = 0f
        player.tilt = 0f
        player.weapon = activeWeapon

        spawnEnemy(EnemyKind.TARGET_RING, xOverride = worldWidth * 0.28f, yOverride = 120f)
        spawnEnemy(EnemyKind.TARGET_RING, xOverride = worldWidth * 0.72f, yOverride = 75f)
        emitHud()
    }

    fun togglePause() {
        when (phase) {
            GamePhase.PLAYING -> {
                phase = GamePhase.PAUSED
                moveLeftHeld = false
                moveRightHeld = false
                shootHeld = false
                emitHud()
            }
            GamePhase.PAUSED -> {
                phase = GamePhase.PLAYING
                emitHud()
            }
            else -> Unit
        }
    }

    fun returnToMenu() {
        clearPlayfield()
        phase = GamePhase.READY
        moveLeftHeld = false
        moveRightHeld = false
        shootHeld = false
        player.x = worldWidth / 2f
        player.vx = 0f
        player.tilt = 0f
        player.weapon = activeWeapon
        seedAttractTargets()
        emitHud()
    }

    fun setMuted(muted: Boolean) {
        soundEffects.isMuted = muted
        emitHud()
    }

    fun toggleMute() {
        setMuted(!soundEffects.isMuted)
    }

    fun movePlayerByDeltaWorld(deltaX: Float) {
        if (phase != GamePhase.PLAYING) return
        val margin = player.width * 0.52f
        player.x = (player.x + deltaX).coerceIn(margin, worldWidth - margin)
        player.tilt = (deltaX * 0.045f).coerceIn(-0.24f, 0.24f)
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        screenTime += dt
        updateClouds(dt)

        when (phase) {
            GamePhase.READY -> stepAttractMode(dt)
            GamePhase.PLAYING -> stepGameplay(dt)
            GamePhase.PAUSED -> Unit
            GamePhase.GAME_OVER -> {
                updateParticles(dt)
                updateShellCasings(dt)
                updateFloatingTexts(dt)
                shakeIntensity = (shakeIntensity - dt * 32f).coerceAtLeast(0f)
            }
        }

        if (hudDirty) {
            emitHud()
        }
    }

    private fun stepAttractMode(dt: Float) {
        player.bobPhase += dt * 3.2f
        player.x = worldWidth * 0.5f + sin(screenTime * 0.9f) * (worldWidth * 0.22f)
        player.y = WORLD_HEIGHT - playerBottomOffset
        player.tilt = cos(screenTime * 0.9f) * 0.14f
        player.recoil = (player.recoil - dt * 6f).coerceAtLeast(0f)
        player.muzzleFlash = (player.muzzleFlash - dt * 11f).coerceAtLeast(0f)

        attractFireTimer -= dt
        if (attractFireTimer <= 0f) {
            attractFireTimer = 1.5f
            player.recoil = 0.65f
            player.muzzleFlash = 0.85f
            bullets.add(
                BulletEntity(
                    x = player.x,
                    y = player.y - player.height * 0.6f,
                    vx = 0f,
                    vy = -900f,
                    radius = 8.5f,
                    weaponType = activeWeapon,
                ),
            )
        }

        enemies.forEach { enemy ->
            enemy.wobblePhase += dt * enemy.wobbleSpeed
            enemy.x = (enemy.baseX + sin(enemy.wobblePhase) * enemy.wobbleAmp)
                .coerceIn(48f, worldWidth - 48f)
            enemy.hitFlash = (enemy.hitFlash - dt * 6f).coerceAtLeast(0f)
            enemy.hitSpin += dt * 1.4f
        }

        val bIter = bullets.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.y += b.vy * dt
            if (b.y < 185f) {
                spawnBurst(b.x, b.y, SunGoldLight, 6, speed = 130f)
                bIter.remove()
            }
        }
        updateParticles(dt)
    }

    private fun stepGameplay(dt: Float) {
        val newWave = 1 + (score / 700)
        if (newWave > wave) {
            wave = newWave
            hudDirty = true
            floatingTexts.add(
                FloatingTextEntity(
                    text = "WAVE $wave!",
                    x = worldWidth * 0.5f,
                    y = WORLD_HEIGHT * 0.34f,
                    vy = -46f,
                    color = SunGoldLight,
                    life = 1.25f,
                    maxLife = 1.25f,
                    scale = 1.45f,
                ),
            )
            spawnRing(worldWidth * 0.5f, WORLD_HEIGHT * 0.34f, SkyCyanBright, 115f)
        }

        // Mini-Boss airship arrives every 3 waves (Wave 3, 6, 9, ...)
        val hasBoss = enemies.any { it.kind == EnemyKind.BOSS_TARGET }
        if (wave >= 3 && wave % 3 == 0 && wave != lastBossWave && !hasBoss) {
            lastBossWave = wave
            spawnEnemy(EnemyKind.BOSS_TARGET, xOverride = worldWidth * 0.5f, yOverride = -85f)
            floatingTexts.add(
                FloatingTextEntity(
                    text = "BOSS INCOMING!",
                    x = worldWidth * 0.5f,
                    y = 210f,
                    vy = -34f,
                    color = CoralBlaze,
                    life = 1.4f,
                    maxLife = 1.4f,
                    scale = 1.35f,
                ),
            )
        }

        // Rare Golden Bonus Star target drifts horizontally across the sky
        goldenTargetTimer -= dt
        if (goldenTargetTimer <= 0f) {
            goldenTargetTimer = 15f + Random.nextFloat() * 8f
            val fromLeft = Random.nextBoolean()
            val startX = if (fromLeft) -45f else worldWidth + 45f
            val yPos = 155f + Random.nextFloat() * 175f
            val golden = EnemyEntity(
                id = nextEnemyId++,
                kind = EnemyKind.GOLDEN_TARGET,
                x = startX,
                y = yPos,
                baseX = startX,
                vy = 0f,
                vx = if (fromLeft) 165f else -165f,
                radius = 30f,
                hp = 1,
                maxHp = 1,
                points = 400,
                wobblePhase = Random.nextFloat() * 6f,
                wobbleAmp = 0f,
                wobbleSpeed = 4.2f,
            )
            enemies.add(golden)
        }

        if (combo > 1) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                combo = 1
                hudDirty = true
            }
        }

        if (rapidFireTimer > 0f) {
            rapidFireTimer = (rapidFireTimer - dt).coerceAtLeast(0f)
            hudDirty = true
        }
        if (shieldTimer > 0f) {
            shieldTimer = (shieldTimer - dt).coerceAtLeast(0f)
            hudDirty = true
        }
        if (targetVisible) {
            targetBarTimer -= dt
            if (targetBarTimer <= 0f) {
                targetVisible = false
                hudDirty = true
            }
        }
        if (levelUpBannerTimer > 0f) {
            levelUpBannerTimer = (levelUpBannerTimer - dt).coerceAtLeast(0f)
            if (levelUpBannerTimer <= 0f) {
                hudDirty = true
            }
        }

        // Player movement
        player.bobPhase += dt * 4.5f
        val dir = (if (moveRightHeld) 1f else 0f) - (if (moveLeftHeld) 1f else 0f)
        val maxSpeed = 530f
        if (dir != 0f) {
            player.vx += dir * 3700f * dt
            player.vx = player.vx.coerceIn(-maxSpeed, maxSpeed)
        } else {
            val friction = 3950f * dt
            if (abs(player.vx) <= friction) {
                player.vx = 0f
            } else {
                player.vx -= kotlin.math.sign(player.vx) * friction
            }
        }

        val margin = player.width * 0.52f
        player.x = (player.x + player.vx * dt).coerceIn(margin, worldWidth - margin)
        if (player.x <= margin || player.x >= worldWidth - margin) {
            player.vx = 0f
        }
        player.y = WORLD_HEIGHT - playerBottomOffset
        val targetTilt = (player.vx / maxSpeed) * 0.24f
        player.tilt += (targetTilt - player.tilt) * (1f - kotlin.math.exp(-14f * dt))

        player.recoil = (player.recoil - dt * 7.5f).coerceAtLeast(0f)
        player.muzzleFlash = (player.muzzleFlash - dt * 13f).coerceAtLeast(0f)
        player.hitFlash = (player.hitFlash - dt * 5f).coerceAtLeast(0f)
        player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        player.fireCooldown = (player.fireCooldown - dt).coerceAtLeast(0f)

        if (shootHeld && player.fireCooldown <= 0f) {
            firePlayerGun()
        }

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnWaveEnemy()
            val difficulty = maxOf(wave, level)
            val baseInterval = (1.32f - (difficulty - 1) * 0.08f).coerceAtLeast(0.46f)
            val widthFactor = (DEFAULT_WORLD_WIDTH / worldWidth).coerceIn(0.62f, 1.15f)
            val bossSlowdown = if (hasBoss) 1.55f else 1f
            spawnTimer = baseInterval * widthFactor * bossSlowdown * (0.82f + Random.nextFloat() * 0.36f)
        }

        updateBullets(dt)
        updateEnemies(dt)
        updatePowerUps(dt)
        updateParticles(dt)
        updateShellCasings(dt)
        updateFloatingTexts(dt)
        updateDrainingHpBars(dt)

        shakeIntensity = (shakeIntensity - dt * 36f).coerceAtLeast(0f)
    }

    private fun firePlayerGun() {
        val isRapid = rapidFireTimer > 0f
        val muzzleX = player.x + sin(player.tilt) * 28f
        val muzzleY = player.y - player.height * 0.60f

        when (activeWeapon) {
            WeaponType.BLASTER -> {
                player.fireCooldown = if (isRapid) 0.085f else 0.155f
                player.recoil = 0.9f
                player.muzzleFlash = 1f
                if (isRapid) {
                    bullets.add(BulletEntity(muzzleX - 12f, muzzleY + 4f, -20f, -1090f, radius = 8.5f, weaponType = WeaponType.BLASTER, length = 30f))
                    bullets.add(BulletEntity(muzzleX + 12f, muzzleY + 4f, 20f, -1090f, radius = 8.5f, weaponType = WeaponType.BLASTER, length = 30f))
                } else {
                    bullets.add(BulletEntity(muzzleX, muzzleY, 0f, -1040f, radius = 9.5f, weaponType = WeaponType.BLASTER, length = 32f))
                }
            }
            WeaponType.SPREAD -> {
                player.fireCooldown = if (isRapid) 0.19f else 0.29f
                player.recoil = 1.25f
                player.muzzleFlash = 1.15f
                val angles = if (isRapid) {
                    listOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)
                } else {
                    listOf(-0.24f, 0f, 0.24f)
                }
                for (a in angles) {
                    val speed = 940f
                    bullets.add(
                        BulletEntity(
                            x = muzzleX + sin(a) * 14f,
                            y = muzzleY,
                            vx = sin(a) * speed,
                            vy = -cos(a) * speed,
                            radius = 8.5f,
                            weaponType = WeaponType.SPREAD,
                            length = 22f,
                        ),
                    )
                }
            }
            WeaponType.LASER -> {
                player.fireCooldown = if (isRapid) 0.17f else 0.27f
                player.recoil = 1.15f
                player.muzzleFlash = 1.2f
                bullets.add(
                    BulletEntity(
                        x = muzzleX,
                        y = muzzleY - 8f,
                        vx = 0f,
                        vy = -1380f,
                        radius = if (isRapid) 11f else 8.5f,
                        weaponType = WeaponType.LASER,
                        damage = if (isRapid) 3 else 2,
                        pierceLeft = if (isRapid) 4 else 3,
                        length = 54f,
                    ),
                )
            }
        }

        // Spinning brass shell casing
        shellCasings.add(
            ShellCasingEntity(
                x = player.x + 19f,
                y = player.y - 18f,
                vx = 115f + Random.nextFloat() * 90f,
                vy = -170f - Random.nextFloat() * 75f,
                rotation = Random.nextFloat() * 6f,
                rotSpeed = 12f + Random.nextFloat() * 10f,
            ),
        )

        val flashColor = weaponAccentColor(activeWeapon)
        for (i in 0 until 4) {
            val spread = (Random.nextFloat() - 0.5f) * 200f
            particles.add(
                ParticleEntity(
                    x = muzzleX,
                    y = muzzleY,
                    vx = spread,
                    vy = -150f - Random.nextFloat() * 150f,
                    radius = 4f + Random.nextFloat() * 4.5f,
                    color = if (i == 0) WarmCream else flashColor,
                    life = 0.17f,
                    maxLife = 0.17f,
                ),
            )
        }

        soundEffects.playShoot(activeWeapon)
    }

    private fun spawnWaveEnemy() {
        val roll = Random.nextFloat()
        val kind = when {
            wave >= 3 && roll < 0.20f -> EnemyKind.BOMBER
            wave >= 2 && roll < 0.43f -> EnemyKind.SPEEDER
            roll < 0.72f -> EnemyKind.TARGET_RING
            else -> EnemyKind.DRONE
        }
        spawnEnemy(kind)
    }

    private fun spawnEnemy(
        kind: EnemyKind,
        xOverride: Float? = null,
        yOverride: Float = -65f,
    ) {
        val radius = when (kind) {
            EnemyKind.TARGET_RING -> 38f
            EnemyKind.DRONE -> 33f
            EnemyKind.SPEEDER -> 28f
            EnemyKind.BOMBER -> 47f
            EnemyKind.GOLDEN_TARGET -> 30f
            EnemyKind.BOSS_TARGET -> 70f
        }
        val spawnMargin = radius + 24f
        val baseX = xOverride ?: (spawnMargin + Random.nextFloat() * (worldWidth - spawnMargin * 2f))
        val speedScale = 1f + (wave - 1) * 0.08f
        val vy = when (kind) {
            EnemyKind.TARGET_RING -> (92f + Random.nextFloat() * 34f) * speedScale
            EnemyKind.DRONE -> (118f + Random.nextFloat() * 40f) * speedScale
            EnemyKind.SPEEDER -> (220f + Random.nextFloat() * 52f) * speedScale
            EnemyKind.BOMBER -> (72f + Random.nextFloat() * 20f) * speedScale
            EnemyKind.GOLDEN_TARGET -> 0f
            EnemyKind.BOSS_TARGET -> 92f
        }
        val hp = when (kind) {
            EnemyKind.TARGET_RING -> 1
            EnemyKind.DRONE -> if (wave >= 3) 3 else 2
            EnemyKind.SPEEDER -> 1
            EnemyKind.BOMBER -> 4 + (wave / 3)
            EnemyKind.GOLDEN_TARGET -> 1
            EnemyKind.BOSS_TARGET -> 16 + wave * 2
        }
        val points = when (kind) {
            EnemyKind.TARGET_RING -> 100
            EnemyKind.DRONE -> 140
            EnemyKind.SPEEDER -> 185
            EnemyKind.BOMBER -> 320
            EnemyKind.GOLDEN_TARGET -> 400
            EnemyKind.BOSS_TARGET -> 1000
        }
        val wobbleAmp = when (kind) {
            EnemyKind.TARGET_RING -> 24f + Random.nextFloat() * 26f
            EnemyKind.DRONE -> 55f + Random.nextFloat() * 45f
            EnemyKind.SPEEDER -> 18f
            EnemyKind.BOMBER -> 38f
            EnemyKind.GOLDEN_TARGET -> 0f
            EnemyKind.BOSS_TARGET -> (worldWidth * 0.30f).coerceAtLeast(100f)
        }
        val wobbleSpeed = when (kind) {
            EnemyKind.TARGET_RING -> 1.8f + Random.nextFloat()
            EnemyKind.DRONE -> 2.7f + Random.nextFloat()
            EnemyKind.SPEEDER -> 4.6f
            EnemyKind.BOMBER -> 1.3f
            EnemyKind.GOLDEN_TARGET -> 4.2f
            EnemyKind.BOSS_TARGET -> 0.85f
        }

        enemies.add(
            EnemyEntity(
                id = nextEnemyId++,
                kind = kind,
                x = baseX,
                y = yOverride,
                baseX = baseX,
                vy = vy,
                radius = radius,
                hp = hp,
                maxHp = hp,
                points = points,
                wobblePhase = Random.nextFloat() * 6.28f,
                wobbleAmp = wobbleAmp,
                wobbleSpeed = wobbleSpeed,
                fireTimer = if (kind == EnemyKind.BOSS_TARGET) 1.8f else 1.5f + Random.nextFloat() * 1.4f,
                stopY = if (kind == EnemyKind.BOSS_TARGET) 195f else -1f,
            ),
        )
    }

    private fun updateBullets(dt: Float) {
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.life -= dt
            b.pulsePhase += dt * 15f

            if (b.life <= 0f || b.y < -60f || b.y > WORLD_HEIGHT + 50f || b.x < -50f || b.x > worldWidth + 50f) {
                iter.remove()
                continue
            }

            if (b.fromEnemy) {
                val dist = hypot(b.x - player.x, b.y - player.y)
                if (dist < b.radius + player.width * 0.36f) {
                    iter.remove()
                    applyDamageToPlayer(16, b.x, b.y)
                }
            } else {
                var removeBullet = false
                val eIter = enemies.iterator()
                while (eIter.hasNext()) {
                    val e = eIter.next()
                    if (e.id == b.lastHitEnemyId) continue
                    val dist = hypot(b.x - e.x, b.y - e.y)
                    if (dist < b.radius + e.radius * 0.96f) {
                        val isBullseye = e.kind == EnemyKind.TARGET_RING && abs(b.x - e.x) < e.radius * 0.34f
                        val prevHp = e.hp.coerceAtLeast(0)
                        val appliedDamage = b.damage.coerceAtLeast(1)
                        e.hp = (e.hp - appliedDamage).coerceAtLeast(0)
                        e.hitFlash = 1f
                        e.hitSpin = 1f
                        b.lastHitEnemyId = e.id
                        b.pierceLeft -= 1

                        // Update live Target Health Bar in top HUD
                        targetVisible = true
                        targetLabel = enemyDisplayName(e.kind)
                        targetHp = e.hp
                        targetMaxHp = e.maxHp
                        targetLastDamage = appliedDamage
                        targetHitId += 1
                        targetBarTimer = if (e.hp <= 0) 1.6f else 2.8f
                        hudDirty = true

                        if (e.hp <= 0) {
                            // Leave behind a brief draining HP bar right where the target was destroyed
                            val barW = if (e.kind == EnemyKind.BOSS_TARGET) e.radius * 1.9f else e.radius * 1.48f
                            val barH = if (e.kind == EnemyKind.BOSS_TARGET) 13f else 9f
                            val topY = e.y - e.radius - (if (e.kind == EnemyKind.BOSS_TARGET) 24f else 18f)
                            drainingHpBars.add(
                                DrainingHpBar(
                                    x = e.x,
                                    y = topY,
                                    width = barW,
                                    height = barH,
                                    startRatio = (prevHp.toFloat() / e.maxHp.coerceAtLeast(1)).coerceIn(0.15f, 1f),
                                    damageText = "-$appliedDamage",
                                    isBoss = e.kind == EnemyKind.BOSS_TARGET,
                                ),
                            )
                            handleEnemyDestroyed(e, isBullseye)
                            eIter.remove()
                        } else {
                            soundEffects.playHit()
                            spawnBurst(b.x, b.y, weaponAccentColor(b.weaponType), 6, speed = 165f)
                            floatingTexts.add(
                                FloatingTextEntity(
                                    text = "-$appliedDamage",
                                    x = b.x + (Random.nextFloat() - 0.5f) * 18f,
                                    y = e.y - e.radius * 0.45f,
                                    vy = -88f,
                                    color = weaponAccentColor(b.weaponType),
                                    life = 0.58f,
                                    maxLife = 0.58f,
                                    scale = if (appliedDamage >= 2) 1.12f else 0.96f,
                                ),
                            )
                        }

                        if (b.pierceLeft <= 0) {
                            removeBullet = true
                            break
                        }
                    }
                }
                if (removeBullet) {
                    iter.remove()
                }
            }
        }
    }

    private fun handleEnemyDestroyed(enemy: EnemyEntity, isBullseye: Boolean) {
        targetsHit += 1
        combo = (combo + 1).coerceAtMost(MAX_COMBO)
        comboTimer = 2.4f
        val bullseyeBonus = if (isBullseye) 50 else 0
        val gained = enemy.points * combo + bullseyeBonus
        score += gained
        lastScoreGainId += 1
        if (score > bestScore) {
            bestScore = score
            isNewBest = true
            onBestScoreChanged(bestScore)
        }
        hudDirty = true

        val burstColor = when (enemy.kind) {
            EnemyKind.TARGET_RING -> TargetRed
            EnemyKind.DRONE -> Color(0xFF9C6DFF)
            EnemyKind.SPEEDER -> Color(0xFFFF66A6)
            EnemyKind.BOMBER -> SunGold
            EnemyKind.GOLDEN_TARGET -> SunGoldLight
            EnemyKind.BOSS_TARGET -> CoralBlaze
        }

        if (isBullseye) {
            soundEffects.playBullseye()
        }
        soundEffects.playExplosion(combo)

        val shakeBump = when (enemy.kind) {
            EnemyKind.BOSS_TARGET -> 18f
            EnemyKind.BOMBER, EnemyKind.GOLDEN_TARGET -> 11f
            else -> 5.5f
        }
        shakeIntensity = (shakeIntensity + shakeBump).coerceAtMost(20f)

        spawnRing(enemy.x, enemy.y, burstColor, enemy.radius * 2.2f)
        val count = when (enemy.kind) {
            EnemyKind.BOSS_TARGET -> 36
            EnemyKind.BOMBER, EnemyKind.GOLDEN_TARGET -> 24
            else -> 14
        }
        spawnBurst(
            enemy.x,
            enemy.y,
            burstColor,
            count = count,
            speed = if (enemy.kind == EnemyKind.BOSS_TARGET) 380f else 260f,
            includeStars = true,
        )

        val label = when {
            enemy.kind == EnemyKind.BOSS_TARGET -> "BOSS +$gained!"
            isBullseye -> "BULLSEYE! +$gained"
            combo >= 2 -> "+$gained x$combo!"
            else -> "+$gained"
        }
        floatingTexts.add(
            FloatingTextEntity(
                text = label,
                x = enemy.x,
                y = enemy.y - 10f,
                color = when {
                    isBullseye || enemy.kind == EnemyKind.GOLDEN_TARGET -> SunGoldLight
                    enemy.kind == EnemyKind.BOSS_TARGET -> SkyCyanBright
                    combo >= 3 -> SunGoldLight
                    else -> WarmCream
                },
                scale = if (isBullseye || enemy.kind == EnemyKind.BOSS_TARGET) 1.28f else if (combo >= 3) 1.18f else 1.0f,
            ),
        )

        // Power-up drops (Golden target & Boss ALWAYS drop; boosted during COLLECT_POWERUP task!)
        val dropChance = when {
            enemy.kind == EnemyKind.GOLDEN_TARGET || enemy.kind == EnemyKind.BOSS_TARGET -> 1.0f
            currentTask.type == LevelTaskType.COLLECT_POWERUP -> 0.50f
            enemy.kind == EnemyKind.BOMBER -> 0.55f
            else -> 0.14f
        }
        if (Random.nextFloat() < dropChance) {
            val kind = when {
                health < 65 && Random.nextFloat() < 0.45f -> PowerUpKind.HEALTH
                Random.nextFloat() < 0.55f -> PowerUpKind.RAPID_FIRE
                else -> PowerUpKind.SHIELD
            }
            powerUps.add(PowerUpEntity(kind = kind, x = enemy.x, y = enemy.y))
        }

        // Advance active level task!
        checkLevelTaskProgress(
            hitIncrement = 1,
            bossDefeated = enemy.kind == EnemyKind.BOSS_TARGET,
        )
    }

    private fun updateEnemies(dt: Float) {
        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            e.hitFlash = (e.hitFlash - dt * 7f).coerceAtLeast(0f)
            e.hitSpin = (e.hitSpin - dt * 2.5f).coerceAtLeast(0f)
            // Smooth trailing HP bar drain so damage chunks stay clearly visible
            val hpDiff = e.displayHp - e.hp
            if (hpDiff > 0.01f) {
                e.displayHp = (e.displayHp - (hpDiff * 5.5f + 0.6f) * dt).coerceAtLeast(e.hp.toFloat())
            } else {
                e.displayHp = e.hp.toFloat()
            }

            if (e.kind == EnemyKind.GOLDEN_TARGET) {
                e.x += e.vx * dt
                e.wobblePhase += dt * e.wobbleSpeed
                e.y += sin(e.wobblePhase) * 45f * dt
                // Sparkling golden trail
                e.smokeTimer -= dt
                if (e.smokeTimer <= 0f) {
                    e.smokeTimer = 0.08f
                    particles.add(
                        ParticleEntity(
                            x = e.x + (Random.nextFloat() - 0.5f) * 20f,
                            y = e.y + (Random.nextFloat() - 0.5f) * 20f,
                            vx = -e.vx * 0.2f,
                            vy = (Random.nextFloat() - 0.5f) * 35f,
                            radius = 6f,
                            color = SunGoldLight,
                            life = 0.35f,
                            maxLife = 0.35f,
                            isStar = true,
                        ),
                    )
                }
                if (e.x < -80f || e.x > worldWidth + 80f) {
                    iter.remove()
                }
                continue
            }

            if (e.kind == EnemyKind.BOSS_TARGET) {
                if (e.y < e.stopY) {
                    e.y += e.vy * dt
                } else {
                    e.wobblePhase += dt * e.wobbleSpeed
                    val newX = (e.baseX + sin(e.wobblePhase) * e.wobbleAmp)
                        .coerceIn(e.radius + 20f, worldWidth - e.radius - 20f)
                    e.tilt = ((newX - e.x) * 0.025f).coerceIn(-0.14f, 0.14f)
                    e.x = newX
                    e.fireTimer -= dt
                    e.chargeRatio = (1f - (e.fireTimer / 0.65f)).coerceIn(0f, 1f)
                    if (e.fireTimer <= 0f) {
                        e.fireTimer = (2.15f - wave * 0.06f).coerceAtLeast(1.35f)
                        e.chargeRatio = 0f
                        // Twin aimed magenta orbs
                        val speed = 285f + wave * 10f
                        listOf(-34f, 34f).forEach { ox ->
                            val dx = player.x - (e.x + ox)
                            val dy = (player.y - e.y).coerceAtLeast(200f)
                            val len = hypot(dx, dy).coerceAtLeast(1f)
                            bullets.add(
                                BulletEntity(
                                    x = e.x + ox,
                                    y = e.y + e.radius * 0.56f,
                                    vx = (dx / len) * speed,
                                    vy = (dy / len) * speed,
                                    radius = 12f,
                                    fromEnemy = true,
                                    life = 4.4f,
                                ),
                            )
                        }
                    }
                }
                continue
            }

            e.y += e.vy * dt
            e.wobblePhase += dt * e.wobbleSpeed
            val newX = (e.baseX + sin(e.wobblePhase) * e.wobbleAmp)
                .coerceIn(e.radius + 14f, worldWidth - e.radius - 14f)
            e.tilt = ((newX - e.x) * 0.08f).coerceIn(-0.28f, 0.28f)
            e.x = newX

            // Speeder rocket smoke puffs
            if (e.kind == EnemyKind.SPEEDER) {
                e.smokeTimer -= dt
                if (e.smokeTimer <= 0f) {
                    e.smokeTimer = 0.055f
                    particles.add(
                        ParticleEntity(
                            x = e.x + (Random.nextFloat() - 0.5f) * 8f,
                            y = e.y - e.radius * 0.9f,
                            vx = (Random.nextFloat() - 0.5f) * 28f,
                            vy = -45f,
                            radius = 6f + Random.nextFloat() * 4f,
                            color = WarmCream.copy(alpha = 0.7f),
                            life = 0.28f,
                            maxLife = 0.28f,
                        ),
                    )
                }
            }

            // Bomber telegraphed plasma orb shot
            if (e.kind == EnemyKind.BOMBER && e.y > 60f && e.y < player.y - 240f) {
                e.fireTimer -= dt
                e.chargeRatio = (1f - (e.fireTimer / 0.65f)).coerceIn(0f, 1f)
                if (e.fireTimer <= 0f) {
                    e.fireTimer = (2.6f - wave * 0.08f).coerceAtLeast(1.45f)
                    e.chargeRatio = 0f
                    val dx = player.x - e.x
                    val dy = (player.y - e.y).coerceAtLeast(180f)
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val speed = 290f + wave * 12f
                    bullets.add(
                        BulletEntity(
                            x = e.x,
                            y = e.y + e.radius * 0.65f,
                            vx = (dx / len) * speed,
                            vy = (dy / len) * speed,
                            radius = 12f,
                            fromEnemy = true,
                            life = 4.2f,
                        ),
                    )
                }
            } else {
                e.chargeRatio = 0f
            }

            // Direct collision with player
            val distToPlayer = hypot(e.x - player.x, e.y - player.y)
            if (distToPlayer < e.radius * 0.85f + player.width * 0.36f) {
                spawnBurst(e.x, e.y, CoralBlaze, 12, speed = 240f)
                iter.remove()
                applyDamageToPlayer(22, e.x, e.y)
                continue
            }

            if (e.y - e.radius > WORLD_HEIGHT + 12f) {
                iter.remove()
                applyDamageToPlayer(12, e.x.coerceIn(40f, worldWidth - 40f), WORLD_HEIGHT - 40f, bypassShield = true)
            }
        }
    }

    private fun updatePowerUps(dt: Float) {
        val iter = powerUps.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.y += p.vy * dt
            p.bobPhase += dt * 5f
            p.x += sin(p.bobPhase) * 28f * dt

            if (p.y > WORLD_HEIGHT + 50f) {
                iter.remove()
                continue
            }

            val dist = hypot(p.x - player.x, p.y - player.y)
            if (dist < p.radius + player.width * 0.5f) {
                soundEffects.playPowerUp()
                when (p.kind) {
                    PowerUpKind.HEALTH -> {
                        health = (health + 25).coerceAtMost(MAX_HEALTH)
                        floatingTexts.add(FloatingTextEntity("+25 HP!", p.x, p.y, color = EmeraldHp, scale = 1.15f))
                        spawnRing(p.x, p.y, EmeraldHp, 72f)
                    }
                    PowerUpKind.RAPID_FIRE -> {
                        rapidFireTimer = RAPID_FIRE_DURATION
                        floatingTexts.add(FloatingTextEntity("RAPID FIRE!", p.x, p.y, color = SunGoldLight, scale = 1.15f))
                        spawnRing(p.x, p.y, SunGold, 72f)
                    }
                    PowerUpKind.SHIELD -> {
                        shieldTimer = SHIELD_DURATION
                        floatingTexts.add(FloatingTextEntity("SHIELD!", p.x, p.y, color = SkyCyanBright, scale = 1.15f))
                        spawnRing(p.x, p.y, SkyCyanBright, 78f)
                    }
                }
                hudDirty = true
                iter.remove()
                checkLevelTaskProgress(powerUpCollected = true)
            }
        }
    }

    private fun checkLevelTaskProgress(
        hitIncrement: Int = 0,
        powerUpCollected: Boolean = false,
        bossDefeated: Boolean = false,
    ) {
        if (phase != GamePhase.PLAYING) return
        val newProgress = when (currentTask.type) {
            LevelTaskType.SCORE -> score
            LevelTaskType.HIT_TARGETS -> taskProgress + hitIncrement
            LevelTaskType.COLLECT_POWERUP -> taskProgress + if (powerUpCollected) 1 else 0
            LevelTaskType.DEFEAT_BOSS -> taskProgress + if (bossDefeated) 1 else 0
        }
        if (newProgress != taskProgress) {
            taskProgress = newProgress.coerceAtMost(currentTask.target)
            hudDirty = true
        }
        if (taskProgress >= currentTask.target) {
            completeCurrentLevel()
        }
    }

    private fun completeCurrentLevel() {
        level += 1
        levelUpId += 1
        levelUpBannerTimer = 2.0f
        score += 200
        health = (health + 15).coerceAtMost(MAX_HEALTH)
        if (score > bestScore) {
            bestScore = score
            isNewBest = true
            onBestScoreChanged(bestScore)
        }
        soundEffects.playLevelUp()
        spawnRing(player.x, player.y, SunGoldLight, 130f)
        spawnBurst(player.x, player.y, SkyCyanBright, 22, speed = 290f, includeStars = true)
        floatingTexts.add(
            FloatingTextEntity(
                text = "LEVEL $level! +200",
                x = worldWidth * 0.5f,
                y = WORLD_HEIGHT * 0.34f,
                vy = -42f,
                color = SunGoldLight,
                life = 1.4f,
                maxLife = 1.4f,
                scale = 1.42f,
            ),
        )

        currentTask = buildTaskForLevel(level, score)
        taskProgress = if (currentTask.type == LevelTaskType.SCORE) score else 0

        // Guarantee a Sky Boss spawns when entering a Defeat Boss level task
        if (currentTask.type == LevelTaskType.DEFEAT_BOSS && enemies.none { it.kind == EnemyKind.BOSS_TARGET }) {
            spawnEnemy(EnemyKind.BOSS_TARGET, xOverride = worldWidth * 0.5f, yOverride = -85f)
        }
        hudDirty = true
    }

    private fun buildTaskForLevel(lvl: Int, currentScore: Int): LevelTask = when (lvl) {
        1 -> LevelTask(1, LevelTaskType.SCORE, "Score 1000", 1000)
        2 -> LevelTask(2, LevelTaskType.HIT_TARGETS, "Hit 10 Targets", 10)
        3 -> LevelTask(3, LevelTaskType.COLLECT_POWERUP, "Get 1 Power-Up", 1)
        4 -> LevelTask(4, LevelTaskType.DEFEAT_BOSS, "Defeat Sky Boss", 1)
        5 -> LevelTask(5, LevelTaskType.SCORE, "Score ${(maxOf(5000, currentScore + 1800))}", maxOf(5000, currentScore + 1800))
        6 -> LevelTask(6, LevelTaskType.HIT_TARGETS, "Hit 18 Targets", 18)
        else -> when ((lvl - 7) % 3) {
            0 -> {
                val targetScore = currentScore + 2000
                LevelTask(lvl, LevelTaskType.SCORE, "Score $targetScore", targetScore)
            }
            1 -> {
                val hits = 14 + (lvl - 5) * 2
                LevelTask(lvl, LevelTaskType.HIT_TARGETS, "Hit $hits Targets", hits)
            }
            else -> LevelTask(lvl, LevelTaskType.DEFEAT_BOSS, "Defeat Sky Boss", 1)
        }
    }

    private fun applyDamageToPlayer(
        amount: Int,
        hitX: Float,
        hitY: Float,
        bypassShield: Boolean = false,
    ) {
        if (phase != GamePhase.PLAYING) return

        if (!bypassShield && shieldTimer > 0f) {
            shieldTimer = 0f
            player.invulnTimer = 0.5f
            spawnRing(player.x, player.y, SkyCyanBright, 95f)
            spawnBurst(player.x, player.y, SkyCyanBright, 14, speed = 260f, includeStars = true)
            floatingTexts.add(FloatingTextEntity("BLOCKED!", player.x, player.y - 54f, color = SkyCyanBright))
            soundEffects.playHit()
            hudDirty = true
            return
        }

        if (!bypassShield && player.invulnTimer > 0f) return

        health = (health - amount).coerceAtLeast(0)
        combo = 1
        comboTimer = 0f
        lastDamageId += 1
        player.hitFlash = 1f
        if (!bypassShield) {
            player.invulnTimer = 0.9f
        }
        shakeIntensity = (shakeIntensity + 13f).coerceAtMost(20f)
        soundEffects.playPlayerHit()
        spawnBurst(hitX, hitY, HazardMagenta, 12, speed = 230f)
        floatingTexts.add(
            FloatingTextEntity(
                text = "-$amount",
                x = hitX,
                y = hitY - 24f,
                color = CoralBlaze,
                scale = 1.05f,
            ),
        )

        if (health <= 0) {
            phase = GamePhase.GAME_OVER
            moveLeftHeld = false
            moveRightHeld = false
            shootHeld = false
            spawnRing(player.x, player.y, CoralBlaze, 140f)
            spawnBurst(player.x, player.y, SunGold, 30, speed = 360f, includeStars = true)
            soundEffects.playGameOver()
        }
        hudDirty = true
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rotation += p.rotSpeed * dt
        }
    }

    private fun updateShellCasings(dt: Float) {
        val iter = shellCasings.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.life -= dt
            if (s.life <= 0f) {
                iter.remove()
                continue
            }
            s.vy += 680f * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.rotation += s.rotSpeed * dt
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val iter = floatingTexts.iterator()
        while (iter.hasNext()) {
            val t = iter.next()
            t.life -= dt
            if (t.life <= 0f) {
                iter.remove()
                continue
            }
            t.y += t.vy * dt
            t.vy *= 0.94f
        }
    }

    private fun updateDrainingHpBars(dt: Float) {
        val iter = drainingHpBars.iterator()
        while (iter.hasNext()) {
            val bar = iter.next()
            bar.life -= dt
            bar.y -= 26f * dt
            if (bar.life <= 0f) {
                iter.remove()
            }
        }
    }

    private fun enemyDisplayName(kind: EnemyKind): String = when (kind) {
        EnemyKind.TARGET_RING -> "BULLSEYE"
        EnemyKind.DRONE -> "SHIELD DRONE"
        EnemyKind.SPEEDER -> "ROCKET"
        EnemyKind.BOMBER -> "BOMBER"
        EnemyKind.GOLDEN_TARGET -> "GOLDEN STAR"
        EnemyKind.BOSS_TARGET -> "SKY BOSS"
    }

    private fun updateClouds(dt: Float) {
        for (c in clouds) {
            c.x += c.speed * dt
            if (c.x > worldWidth + 160f) {
                c.x = -160f
                c.y = 70f + Random.nextFloat() * 520f
            }
        }
    }

    private fun spawnBurst(
        x: Float,
        y: Float,
        color: Color,
        count: Int,
        speed: Float,
        includeStars: Boolean = false,
    ) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 6.28318f
            val spd = speed * (0.35f + Random.nextFloat() * 0.85f)
            val life = 0.28f + Random.nextFloat() * 0.34f
            particles.add(
                ParticleEntity(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    radius = 5f + Random.nextFloat() * 9f,
                    color = when {
                        i % 4 == 0 -> WarmCream
                        i % 4 == 1 -> SunGoldLight
                        else -> color
                    },
                    life = life,
                    maxLife = life,
                    gravity = 160f,
                    isStar = includeStars && i % 3 == 0,
                    rotation = Random.nextFloat() * 6f,
                    rotSpeed = (Random.nextFloat() - 0.5f) * 14f,
                ),
            )
        }
    }

    private fun spawnRing(x: Float, y: Float, color: Color, maxRadius: Float) {
        particles.add(
            ParticleEntity(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                radius = maxRadius,
                color = color,
                life = 0.32f,
                maxLife = 0.32f,
                isRing = true,
            ),
        )
    }

    private fun weaponAccentColor(weapon: WeaponType): Color = when (weapon) {
        WeaponType.BLASTER -> SunGoldLight
        WeaponType.SPREAD -> EmeraldHp
        WeaponType.LASER -> SkyCyanBright
    }

    private fun seedClouds() {
        clouds.clear()
        repeat(7) { idx ->
            clouds.add(
                CloudEntity(
                    x = (idx * 130f) % (worldWidth + 240f) - 100f,
                    y = 85f + (idx * 73f) % 460f,
                    scale = 0.65f + (idx % 3) * 0.32f,
                    speed = 16f + (idx % 4) * 9f,
                    alpha = 0.32f + (idx % 3) * 0.14f,
                ),
            )
        }
    }

    private fun seedAttractTargets() {
        enemies.clear()
        val xs = listOf(0.20f, 0.50f, 0.80f)
        val kinds = listOf(EnemyKind.TARGET_RING, EnemyKind.GOLDEN_TARGET, EnemyKind.BOMBER)
        xs.forEachIndexed { i, frac ->
            spawnEnemy(
                kind = kinds[i],
                xOverride = worldWidth * frac,
                yOverride = 215f + (if (i == 1) -45f else 22f),
            )
        }
    }

    private fun clearPlayfield() {
        bullets.clear()
        enemies.clear()
        particles.clear()
        shellCasings.clear()
        powerUps.clear()
        floatingTexts.clear()
        drainingHpBars.clear()
        targetVisible = false
        targetBarTimer = 0f
    }

    private fun emitHud() {
        hudDirty = false
        _hudState.value = HudState(
            phase = phase,
            score = score,
            bestScore = bestScore,
            isNewBest = isNewBest,
            health = health,
            maxHealth = MAX_HEALTH,
            wave = wave,
            level = level,
            taskLabel = currentTask.label,
            taskProgress = taskProgress.coerceAtMost(currentTask.target),
            taskTarget = currentTask.target,
            levelUpId = levelUpId,
            levelUpBannerVisible = levelUpBannerTimer > 0f,
            combo = combo,
            targetsHit = targetsHit,
            activeWeapon = activeWeapon,
            rapidFireRemaining = rapidFireTimer,
            shieldRemaining = shieldTimer,
            isMuted = soundEffects.isMuted,
            lastScoreGainId = lastScoreGainId,
            lastDamageId = lastDamageId,
            targetVisible = targetVisible,
            targetLabel = targetLabel,
            targetHp = targetHp,
            targetMaxHp = targetMaxHp,
            targetLastDamage = targetLastDamage,
            targetHitId = targetHitId,
        )
    }
}
