package com.tidebreaker.weather;

import com.tidebreaker.weather.marineapi.MarineForecastClient;
import java.util.Map;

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
        String raw = client.fetchObservation(station);   
        double waveFeet = 0;
        double windKnots = 0;
        for (String part : raw.split(";")) {
            String[] pair = part.split("=");
            switch (pair[0]) {
                case "WVHT" -> waveFeet = Double.parseDouble(pair[1].replace("ft", ""));
                case "WSPD" -> windKnots = Double.parseDouble(pair[1].replace("kt", ""));
                default -> { }  // the feed has more fields than the school needs
            }
        }
        return new SurfReport(beach, waveFeet * METERS_PER_FOOT, windKnots * KMH_PER_KNOT);
    }
}
