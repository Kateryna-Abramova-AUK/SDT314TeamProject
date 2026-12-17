package com.tidebreaker.weather;

import com.tidebreaker.weather.marineapi.MarineForecastClient;
import java.util.Map;


/**
 * Design pattern: Adapter and Proxy.
 * Purpose: MarineForecastConditions translates provider observations to domain reports and caches the same interface.
 * Usage: Depend on ConditionsService; wrap MarineForecastConditions with CachedConditions for reuse.
 */
public final class MarineForecastConditions implements ConditionsService {
    private static final double METERS_PER_FOOT = 0.3048;
    private static final double KMH_PER_KNOT = 1.852;

    private static final Map<String, String> STATION_FOR_BEACH = Map.of(
            "North Beach", "NB-042",
            "South Point", "SP-017");

    private final MarineForecastClient client;

    public MarineForecastConditions(MarineForecastClient client) {
        this.client = client;
    }

    @Override public SurfReport currentReport(String beach) {
        String station = STATION_FOR_BEACH.get(beach);
        if (station == null) {
            throw new IllegalArgumentException("No forecast station for " + beach);
        }
        String observation = client.fetchObservation(station);
        double waveHeightFeet = Double.NaN;
        double windSpeedKnots = Double.NaN;
        for (String field : observation.split(";")) {
            String[] fieldAndValue = field.split("=", 2);
            switch (fieldAndValue[0]) {
                case "WVHT" -> waveHeightFeet = parseMeasurement(fieldAndValue, "ft");
                case "WSPD" -> windSpeedKnots = parseMeasurement(fieldAndValue, "kt");
                default -> { }  // Ignore provider fields outside the surf safety assessment.
            }
        }
        return new SurfReport(beach, waveHeightFeet * METERS_PER_FOOT, windSpeedKnots * KMH_PER_KNOT);
    }

    private static double parseMeasurement(String[] fieldAndValue, String unit) {
        if (fieldAndValue.length != 2 || !fieldAndValue[1].endsWith(unit)) {
            throw new IllegalArgumentException("Invalid marine measurement: " + fieldAndValue[0]);
        }
        String measurement = fieldAndValue[1];
        return Double.parseDouble(measurement.substring(0, measurement.length() - unit.length()));
    }
}
