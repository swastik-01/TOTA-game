package com.outofbounds;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;

final class Haptics {
    private Haptics() {
    }

    static void tick(View view) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    static void success(Context context, View fallbackView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            fallbackView.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        } else {
            fallbackView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
        Vibrator vibrator = vibrator(context);
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 35, 45, 70}, -1));
    }

    private static Vibrator vibrator(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return manager == null ? null : manager.getDefaultVibrator();
        }
        return (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }
}
