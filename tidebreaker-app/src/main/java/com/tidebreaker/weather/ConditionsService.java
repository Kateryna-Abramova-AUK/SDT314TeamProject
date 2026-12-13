package com.tidebreaker.weather;

/** Surf conditions in the units the school works with (metres, km/h) and by beach name. */
public interface ConditionsService {
    SurfReport currentReport(String beach);

    default SurfReport refreshReport(String beach) {
        return currentReport(beach);
    }
}
