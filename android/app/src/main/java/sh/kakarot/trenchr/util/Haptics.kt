package sh.kakarot.trenchr.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object Haptics {
    private fun vibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /** Crisp micro-tick when scrubbing candles on the interactive OHLCV chart. */
    fun tick(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
        } else {
            vib.vibrate(VibrationEffect.createOneShot(8L, 48))
        }
    }

    /** Subtle confirmation click when saving an alert or completing a swap. */
    fun confirm(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        } else {
            vib.vibrate(VibrationEffect.createOneShot(18L, 120))
        }
    }

    /** Distinct heavy detent when thumb crosses top winners' avg entry or locks onto a camera QR/CA. */
    fun detent(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
        } else {
            vib.vibrate(VibrationEffect.createOneShot(26L, 180))
        }
    }

    /** Tactile double-pulse Geiger warning when opening Swap Guard on a risky or exit-crowded pool. */
    fun warning(context: Context) {
        val vib = vibrator(context) ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
        } else {
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 28L, 45L, 42L), intArrayOf(0, 190, 0, 230), -1))
        }
    }
}
