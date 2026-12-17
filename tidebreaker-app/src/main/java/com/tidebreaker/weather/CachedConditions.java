package com.tidebreaker.weather;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Reuses recent surf reports by beach to limit requests to the forecast provider. */

/**
 * Design pattern: Adapter and Proxy.
 * Purpose: CachedConditions translates provider observations to domain reports and caches the same interface.
 * Usage: Depend on ConditionsService; wrap MarineForecastConditions with CachedConditions for reuse.
 */
public final class CachedConditions implements ConditionsService {
    private record Entry(SurfReport report, Instant fetchedAt) { }

    private final ConditionsService source;
    private final Duration maxAge;
    private final Map<String, Entry> cache = new HashMap<>();
    private int lookups = 0;

    public CachedConditions(ConditionsService source, Duration maxAge) {
        this.source = Objects.requireNonNull(source);
        this.maxAge = Objects.requireNonNull(maxAge);
        if (maxAge.isNegative()) {
            throw new IllegalArgumentException("Cache age cannot be negative");
        }
    }

    @Override public synchronized SurfReport currentReport(String beach) {
        lookups++;
        Entry entry = cache.get(beach);
        if (entry == null || !Instant.now().isBefore(entry.fetchedAt().plus(maxAge))) {
            entry = new Entry(source.currentReport(beach), Instant.now());
            cache.put(beach, entry);
        }
        return entry.report();
    }

    /** Drops the stored report, e.g. when a lifeguard radios in that the swell has changed. */
    public synchronized void invalidate(String beach) {
        cache.remove(beach);
    }

    @Override public synchronized SurfReport refreshReport(String beach) {
        invalidate(beach);
        lookups++;
        SurfReport report = source.refreshReport(beach);
        cache.put(beach, new Entry(report, Instant.now()));
        return report;
    }

    public synchronized int lookups() { return lookups; }
}
