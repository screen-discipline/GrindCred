package com.grindcred.steps.service.overlay

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresPermission

object HapticController {
    private var lastHapticTime = 0L
    private const val THROTTLE_MS = 200L

    @RequiresPermission(Manifest.permission.VIBRATE)
    fun vibrate(context: Context, durationMs: Long, hapticEnabled: Boolean) {
        if (!hapticEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastHapticTime < THROTTLE_MS) return
        lastHapticTime = now

        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }
}
