package com.tidebreaker.weather;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Stands in front of a slow, rate-limited conditions service
 * and reuses a report while it is fresh
 */
public final class CachedConditions implements ConditionsService {
    private record Entry(SurfReport report, Instant fetchedAt) { }

    private final ConditionsService source;
    private final Duration maxAge;
    private final Map<String, Entry> cache = new HashMap<>();
    private int lookups = 0;

    public CachedConditions(ConditionsService source, Duration maxAge) {
        this.source = source;
        this.maxAge = maxAge;
    }

    @Override public synchronized SurfReport currentReport(String beach) {
        lookups++;
        Entry entry = cache.get(beach);
        if (entry == null || entry.fetchedAt().plus(maxAge).isBefore(Instant.now())) {
            entry = new Entry(source.currentReport(beach), Instant.now());
            cache.put(beach, entry);
        }
        return entry.report();
    }

    /** Drops the stored report, e.g. when a lifeguard radios in that the swell has changed. */
    public synchronized void invalidate(String beach) {
        cache.remove(beach);
    }

    public synchronized int lookups() { return lookups; }
}
