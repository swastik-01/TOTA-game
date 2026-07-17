package com.outofbounds;

final class DeviceSignals {
    int brightnessPercent = -1;
    boolean brightnessKnown;
    boolean airplaneModeOn;
    boolean airplaneModeKnown;
    boolean charging;
    boolean chargingKnown;
    int batteryPercent = -1;
    int mediaVolume = -1;
    int maxMediaVolume = -1;
    boolean volumeKnown;
    boolean darkMode;
    boolean darkModeKnown;
    boolean landscape;
    boolean orientationKnown;
    boolean rotationLockOn;
    boolean rotationLockKnown;
    long localEpochDay;
    boolean dateKnown;
    boolean accelerometerAvailable;
    long appReturnToken;
    long shakeToken;
    long volumeKeyToken;

    DeviceSignals copy() {
        DeviceSignals copy = new DeviceSignals();
        copy.brightnessPercent = brightnessPercent;
        copy.brightnessKnown = brightnessKnown;
        copy.airplaneModeOn = airplaneModeOn;
        copy.airplaneModeKnown = airplaneModeKnown;
        copy.charging = charging;
        copy.chargingKnown = chargingKnown;
        copy.batteryPercent = batteryPercent;
        copy.mediaVolume = mediaVolume;
        copy.maxMediaVolume = maxMediaVolume;
        copy.volumeKnown = volumeKnown;
        copy.darkMode = darkMode;
        copy.darkModeKnown = darkModeKnown;
        copy.landscape = landscape;
        copy.orientationKnown = orientationKnown;
        copy.rotationLockOn = rotationLockOn;
        copy.rotationLockKnown = rotationLockKnown;
        copy.localEpochDay = localEpochDay;
        copy.dateKnown = dateKnown;
        copy.accelerometerAvailable = accelerometerAvailable;
        copy.appReturnToken = appReturnToken;
        copy.shakeToken = shakeToken;
        copy.volumeKeyToken = volumeKeyToken;
        return copy;
    }
}
