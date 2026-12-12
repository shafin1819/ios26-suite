package com.ios26.suite.core

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object Haptics {
    private var vibrator: Vibrator? = null

    fun init(ctx: Context) {
        vibrator = ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
    }

    private fun play(effectId: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        v.vibrate(VibrationEffect.createPredefined(effectId))
    }

    fun tick() = play(VibrationEffect.EFFECT_TICK)
    fun click() = play(VibrationEffect.EFFECT_CLICK)
    fun heavy() = play(VibrationEffect.EFFECT_HEAVY_CLICK)
    fun reject() = play(VibrationEffect.EFFECT_DOUBLE_CLICK)
}
