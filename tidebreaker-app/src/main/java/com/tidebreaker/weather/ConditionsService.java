package com.tidebreaker.weather;

/** Surf conditions in the units the school works with (metres, km/h) and by beach name. */

/**
 * Design pattern: Adapter and Proxy.
 * Purpose: ConditionsService translates provider observations to domain reports and caches the same interface.
 * Usage: Depend on ConditionsService; wrap MarineForecastConditions with CachedConditions for reuse.
 */
public interface ConditionsService {
    SurfReport currentReport(String beach);

    default SurfReport refreshReport(String beach) {
        return currentReport(beach);
    }
}
