package com.outofbounds;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.provider.Settings;

import java.time.LocalDate;

final class SystemSignalReader {
    private final Context context;
    private final AudioManager audioManager;
    private final DeviceCapabilities capabilities;

    SystemSignalReader(Context context, DeviceCapabilities capabilities) {
        this.context = context.getApplicationContext();
        this.audioManager = (AudioManager) this.context.getSystemService(Context.AUDIO_SERVICE);
        this.capabilities = capabilities;
    }

    DeviceSignals read(long appReturnToken, long shakeToken, long volumeKeyToken) {
        DeviceSignals signals = new DeviceSignals();
        readBrightness(signals);
        readAirplaneMode(signals);
        readBattery(signals);
        readAudio(signals);
        Configuration configuration = context.getResources().getConfiguration();
        signals.darkMode = (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        signals.darkModeKnown = true;
        signals.landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        signals.orientationKnown = configuration.orientation != Configuration.ORIENTATION_UNDEFINED;
        readRotationLock(signals);
        signals.localEpochDay = LocalDate.now().toEpochDay();
        signals.dateKnown = true;
        signals.accelerometerAvailable = capabilities.accelerometerAvailable();
        signals.appReturnToken = appReturnToken;
        signals.shakeToken = shakeToken;
        signals.volumeKeyToken = volumeKeyToken;
        return signals;
    }

    private void readBrightness(DeviceSignals signals) {
        try {
            int raw = Settings.System.getInt(context.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
            signals.brightnessPercent = Math.max(0, Math.min(100, Math.round(raw * 100f / 255f)));
            signals.brightnessKnown = true;
        } catch (Settings.SettingNotFoundException | SecurityException ignored) {
            signals.brightnessPercent = -1;
            signals.brightnessKnown = false;
        }
    }

    private void readAirplaneMode(DeviceSignals signals) {
        try {
            signals.airplaneModeOn = Settings.Global.getInt(
                    context.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON,
                    0
            ) == 1;
            signals.airplaneModeKnown = true;
        } catch (SecurityException ignored) {
            signals.airplaneModeOn = false;
            signals.airplaneModeKnown = false;
        }
    }

    private void readRotationLock(DeviceSignals signals) {
        try {
            int accelerometerRotation = Settings.System.getInt(
                    context.getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION,
                    1
            );
            signals.rotationLockOn = accelerometerRotation == 0;
            signals.rotationLockKnown = true;
        } catch (SecurityException ignored) {
            signals.rotationLockOn = false;
            signals.rotationLockKnown = false;
        }
    }

    private void readBattery(DeviceSignals signals) {
        Intent battery = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) {
            signals.batteryPercent = -1;
            signals.charging = false;
            signals.chargingKnown = false;
            return;
        }

        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        signals.batteryPercent = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : -1;

        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        signals.charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL
                || plugged != 0;
        signals.chargingKnown = true;
    }

    private void readAudio(DeviceSignals signals) {
        if (audioManager == null) {
            signals.mediaVolume = -1;
            signals.maxMediaVolume = -1;
            signals.volumeKnown = false;
            return;
        }
        signals.mediaVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        signals.maxMediaVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        signals.volumeKnown = signals.mediaVolume >= 0 && signals.maxMediaVolume >= 0;
    }
}
