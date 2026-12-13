package com.tidebreaker.weather.marineapi;

import java.util.HashMap;
import java.util.Map;

/**
 * Simulated marine forecast client. Observations are keyed by station code and use the
 * provider's wire format, such as "WVHT=3.0ft;WSPD=9kt".
 */
public final class MarineForecastClient {
    private final Map<String, String> latestObservations = new HashMap<>();
    private int requestCount = 0;

    public MarineForecastClient() {
        this(Map.of("NB-042", "WVHT=3.0ft;WSPD=9kt", "SP-017", "WVHT=6.5ft;WSPD=14kt"));
    }

    public MarineForecastClient(Map<String, String> initialObservations) {
        latestObservations.putAll(initialObservations);
    }

    public String fetchObservation(String stationCode) {
        requestCount++;
        String observation = latestObservations.get(stationCode);
        if (observation == null) {
            throw new IllegalArgumentException("Unknown station " + stationCode);
        }
        return observation;
    }

    /** Stands in for the provider publishing a new reading. */
    public void publishObservation(String stationCode, String observation) {
        latestObservations.put(stationCode, observation);
    }

    public int requestCount() { return requestCount; }
}
