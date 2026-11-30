package com.tidebreaker.weather.marineapi;

import java.util.HashMap;
import java.util.Map;

/**
 * Client library of the regional marine forecast provider (third-party code, not ours to change).
 * Works with station codes and returns raw observations such as "WVHT=3.0ft;WSPD=9kt".
 */
public final class MarineForecastClient {
    private final Map<String, String> latestObservations = new HashMap<>();
    private int requestCount = 0;

    public MarineForecastClient() {
        latestObservations.put("NB-042", "WVHT=3.0ft;WSPD=9kt");
        latestObservations.put("SP-017", "WVHT=6.5ft;WSPD=14kt");
    }

    /** Remote call: slow and rate-limited by the provider. */
    public String fetchObservation(String stationCode) {
        requestCount++;
        System.out.println("  (marine API request #" + requestCount + " for station " + stationCode + ")");
        String raw = latestObservations.get(stationCode);
        if (raw == null) {
            throw new IllegalArgumentException("Unknown station " + stationCode);
        }
        return raw;
    }

    /** Stands in for the provider publishing a new reading. */
    public void publishObservation(String stationCode, String raw) {
        latestObservations.put(stationCode, raw);
    }

    public int requestCount() { return requestCount; }
}
