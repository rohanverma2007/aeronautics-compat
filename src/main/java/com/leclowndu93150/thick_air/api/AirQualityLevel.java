package com.leclowndu93150.thick_air.api;

public enum AirQualityLevel {
    GREEN, BLUE, YELLOW, RED;

    public boolean isBetterThan(AirQualityLevel other) {
        return this.ordinal() < other.ordinal();
    }

    public double getAirProviderRadius() {
        return 0.0;
    }
}
