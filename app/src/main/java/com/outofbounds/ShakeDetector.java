package com.outofbounds;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

final class ShakeDetector implements SensorEventListener {
    interface Listener {
        void onShake();
    }

    private static final float GRAVITY_EARTH = 9.80665f;
    private static final float SHAKE_G_FORCE = 2.7f;
    private static final long SHAKE_COOLDOWN_MS = 650L;

    private final Listener listener;
    private long lastShakeMs;

    ShakeDetector(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }
        float x = event.values[0] / GRAVITY_EARTH;
        float y = event.values[1] / GRAVITY_EARTH;
        float z = event.values[2] / GRAVITY_EARTH;
        float gForce = (float) Math.sqrt(x * x + y * y + z * z);
        long now = SystemClock.elapsedRealtime();
        if (gForce > SHAKE_G_FORCE && now - lastShakeMs > SHAKE_COOLDOWN_MS) {
            lastShakeMs = now;
            listener.onShake();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
