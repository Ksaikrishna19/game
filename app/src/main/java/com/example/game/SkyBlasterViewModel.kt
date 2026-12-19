package com.example.game

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow

class SkyBlasterViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val soundEffects = SoundEffects().apply {
        isMuted = prefs.getBoolean(KEY_MUTED, false)
    }

    val engine: GameEngine = GameEngine(
        soundEffects = soundEffects,
        bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
        onBestScoreChanged = { newBest ->
            prefs.edit().putInt(KEY_BEST_SCORE, newBest).apply()
        },
    )

    val hudState: StateFlow<HudState> = engine.hudState

    fun startGame() = engine.startNewGame()

    fun restartGame() = engine.startNewGame()

    fun togglePause() = engine.togglePause()

    fun returnToMenu() = engine.returnToMenu()

    fun toggleMute() {
        engine.toggleMute()
        prefs.edit().putBoolean(KEY_MUTED, soundEffects.isMuted).apply()
    }

    fun selectWeapon(weapon: WeaponType) = engine.selectWeapon(weapon)

    fun setMoveLeft(held: Boolean) {
        engine.moveLeftHeld = held
    }

    fun setMoveRight(held: Boolean) {
        engine.moveRightHeld = held
    }

    fun setShoot(held: Boolean) {
        engine.shootHeld = held
    }

    fun onPauseLifecycle() {
        if (hudState.value.phase == GamePhase.PLAYING) {
            engine.togglePause()
        }
    }

    override fun onCleared() {
        soundEffects.release()
        super.onCleared()
    }

    private companion object {
        const val PREFS_NAME = "skyblaster_prefs"
        const val KEY_BEST_SCORE = "best_score"
        const val KEY_MUTED = "muted"
    }
}
