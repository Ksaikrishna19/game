package com.example.game

import androidx.compose.ui.graphics.Color

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

enum class WeaponType {
    BLASTER,
    SPREAD,
    LASER,
}

enum class EnemyKind {
    TARGET_RING,
    DRONE,
    SPEEDER,
    BOMBER,
    GOLDEN_TARGET,
    BOSS_TARGET,
}

enum class PowerUpKind {
    HEALTH,
    RAPID_FIRE,
    SHIELD,
}

enum class LevelTaskType {
    SCORE,
    HIT_TARGETS,
    COLLECT_POWERUP,
    DEFEAT_BOSS,
}

data class LevelTask(
    val level: Int,
    val type: LevelTaskType,
    val label: String,
    val target: Int,
)

data class HudState(
    val phase: GamePhase = GamePhase.READY,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
    val health: Int = MAX_HEALTH,
    val maxHealth: Int = MAX_HEALTH,
    val wave: Int = 1,
    val level: Int = 1,
    val taskLabel: String = "Score 1000",
    val taskProgress: Int = 0,
    val taskTarget: Int = 1000,
    val levelUpId: Int = 0,
    val levelUpBannerVisible: Boolean = false,
    val combo: Int = 1,
    val targetsHit: Int = 0,
    val activeWeapon: WeaponType = WeaponType.BLASTER,
    val rapidFireRemaining: Float = 0f,
    val shieldRemaining: Float = 0f,
    val isMuted: Boolean = false,
    val lastScoreGainId: Int = 0,
    val lastDamageId: Int = 0,
    val targetVisible: Boolean = false,
    val targetLabel: String = "",
    val targetHp: Int = 0,
    val targetMaxHp: Int = 1,
    val targetLastDamage: Int = 0,
    val targetHitId: Int = 0,
)

class PlayerEntity(
    var x: Float = 300f,
    var y: Float = 790f,
    var vx: Float = 0f,
    var width: Float = 82f,
    var height: Float = 92f,
    var recoil: Float = 0f,
    var muzzleFlash: Float = 0f,
    var tilt: Float = 0f,
    var hitFlash: Float = 0f,
    var invulnTimer: Float = 0f,
    var fireCooldown: Float = 0f,
    var bobPhase: Float = 0f,
    var weapon: WeaponType = WeaponType.BLASTER,
)

class BulletEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var fromEnemy: Boolean = false,
    var weaponType: WeaponType = WeaponType.BLASTER,
    var damage: Int = 1,
    var pierceLeft: Int = 1,
    var lastHitEnemyId: Long = -1L,
    var life: Float = 2.5f,
    var pulsePhase: Float = 0f,
    var length: Float = 28f,
)

class EnemyEntity(
    val id: Long,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var baseX: Float,
    var vy: Float,
    var vx: Float = 0f,
    var radius: Float,
    var hp: Int,
    var maxHp: Int,
    var displayHp: Float = hp.toFloat(),
    var points: Int,
    var wobblePhase: Float,
    var wobbleAmp: Float,
    var wobbleSpeed: Float,
    var hitFlash: Float = 0f,
    var hitSpin: Float = 0f,
    var fireTimer: Float = 2.2f,
    var chargeRatio: Float = 0f,
    var tilt: Float = 0f,
    var smokeTimer: Float = 0f,
    var stopY: Float = -1f,
)

class DrainingHpBar(
    var x: Float,
    var y: Float,
    var width: Float,
    var height: Float,
    val startRatio: Float,
    var life: Float = 0.42f,
    val maxLife: Float = 0.42f,
    val damageText: String,
    val isBoss: Boolean = false,
)

class ParticleEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var gravity: Float = 0f,
    var isStar: Boolean = false,
    var isRing: Boolean = false,
    var rotation: Float = 0f,
    var rotSpeed: Float = 0f,
)

class ShellCasingEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotation: Float,
    var rotSpeed: Float,
    var life: Float = 0.85f,
)

class PowerUpEntity(
    val kind: PowerUpKind,
    var x: Float,
    var y: Float,
    var vy: Float = 115f,
    var radius: Float = 26f,
    var bobPhase: Float = 0f,
)

class FloatingTextEntity(
    val text: String,
    var x: Float,
    var y: Float,
    var vy: Float = -95f,
    val color: Color,
    var life: Float = 0.9f,
    val maxLife: Float = 0.9f,
    val scale: Float = 1f,
)

class CloudEntity(
    var x: Float,
    var y: Float,
    var scale: Float,
    var speed: Float,
    var alpha: Float,
)

const val WORLD_HEIGHT = 1000f
const val DEFAULT_WORLD_WIDTH = 600f
const val MAX_HEALTH = 100
const val MAX_COMBO = 5
const val RAPID_FIRE_DURATION = 7.0f
const val SHIELD_DURATION = 8.0f
