package com.outofbounds;

final class DeviceCapabilities {
    private final boolean accelerometerAvailable;

    DeviceCapabilities(boolean accelerometerAvailable) {
        this.accelerometerAvailable = accelerometerAvailable;
    }

    static DeviceCapabilities allSupportedForTests() {
        return new DeviceCapabilities(true);
    }

    boolean accelerometerAvailable() {
        return accelerometerAvailable;
    }
}
