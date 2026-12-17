package com.tidebreaker.weather;

import com.tidebreaker.gear.SkillLevel;
import java.util.Locale;


/**
 * Design pattern: Adapter and Proxy.
 * Purpose: SurfReport translates provider observations to domain reports and caches the same interface.
 * Usage: Depend on ConditionsService; wrap MarineForecastConditions with CachedConditions for reuse.
 */
public record SurfReport(String beach, double waveHeightMeters, double windKmh) {
    public SurfReport {
        if (!Double.isFinite(waveHeightMeters) || waveHeightMeters < 0
                || !Double.isFinite(windKmh) || windKmh < 0) {
            throw new IllegalArgumentException("Invalid forecast measurements for " + beach);
        }
    }


    public boolean isSafeFor(SkillLevel level) {
        return switch (level) {
            case BEGINNER -> waveHeightMeters <= 1.2 && windKmh <= 25;
            case ADVANCED -> waveHeightMeters <= 3.0 && windKmh <= 40;
        };
    }

    @Override public String toString() {
        return String.format(Locale.US, "%s: %.1f m waves, %.0f km/h wind", beach, waveHeightMeters, windKmh);
    }
}
