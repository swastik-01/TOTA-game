package com.outofbounds;

final class PuzzleEvaluator {
    private static final int LOW_BRIGHTNESS_THRESHOLD = 5;
    private static final int HIGH_BRIGHTNESS_THRESHOLD = 95;

    private PuzzleEvaluator() {
    }

    static boolean isSolved(Puzzle puzzle, DeviceSignals signals, long baselineEpochDay) {
        switch (puzzle.conditionType) {
            case BRIGHTNESS_LOW:
                return signals.brightnessKnown
                        && signals.brightnessPercent >= 0
                        && signals.brightnessPercent <= LOW_BRIGHTNESS_THRESHOLD;
            case BRIGHTNESS_HIGH:
                return signals.brightnessKnown && signals.brightnessPercent >= HIGH_BRIGHTNESS_THRESHOLD;
            case AIRPLANE_ON:
                return signals.airplaneModeKnown && signals.airplaneModeOn;
            case AIRPLANE_OFF:
                return signals.airplaneModeKnown && !signals.airplaneModeOn;
            case CHARGING:
                return signals.chargingKnown && signals.charging;
            case APP_RETURNED:
                return signals.appReturnToken > 0;
            case VOLUME_MAX:
                return signals.volumeKnown && signals.maxMediaVolume > 0 && signals.mediaVolume >= signals.maxMediaVolume;
            case VOLUME_MIN:
                return signals.volumeKnown && signals.mediaVolume == 0;
            case DATE_YESTERDAY:
                return signals.dateKnown && baselineEpochDay > 0 && signals.localEpochDay <= baselineEpochDay - 1;
            case SHAKE:
                return signals.accelerometerAvailable && signals.shakeToken > 0;
            case DARK_MODE:
                return signals.darkModeKnown && signals.darkMode;
            case LIGHT_MODE:
                return signals.darkModeKnown && !signals.darkMode;
            case LANDSCAPE:
                return signals.orientationKnown && signals.landscape;
            case PORTRAIT:
                return signals.orientationKnown && !signals.landscape;
            case ROTATION_LOCK_ON:
                return signals.rotationLockKnown && signals.rotationLockOn;
            case ROTATION_LOCK_OFF:
                return signals.rotationLockKnown && !signals.rotationLockOn;
            default:
                return false;
        }
    }
}
