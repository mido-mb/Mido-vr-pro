package com.example.game

import android.content.Context

data class ProControlsConfig(
    val adsGyroSensitivity: Float = 0.75f,
    val autoFireOnLock: Boolean = false,
    val hudOpacity: Float = 0.90f
)

object ProControlsPrefs {
    private const val PREFS_NAME = "mido_pro_controls"
    private const val KEY_ADS_GYRO = "ads_gyro_sens"
    private const val KEY_AUTO_FIRE = "auto_fire_on_lock"
    private const val KEY_HUD_OPACITY = "hud_opacity"

    fun load(context: Context): ProControlsConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ProControlsConfig(
            adsGyroSensitivity = prefs.getFloat(KEY_ADS_GYRO, 0.75f).coerceIn(0.3f, 2.5f),
            autoFireOnLock = prefs.getBoolean(KEY_AUTO_FIRE, false),
            hudOpacity = prefs.getFloat(KEY_HUD_OPACITY, 0.90f).coerceIn(0.45f, 1.0f)
        )
    }

    fun save(context: Context, config: ProControlsConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_ADS_GYRO, config.adsGyroSensitivity.coerceIn(0.3f, 2.5f))
            .putBoolean(KEY_AUTO_FIRE, config.autoFireOnLock)
            .putFloat(KEY_HUD_OPACITY, config.hudOpacity.coerceIn(0.45f, 1.0f))
            .apply()
    }
}
