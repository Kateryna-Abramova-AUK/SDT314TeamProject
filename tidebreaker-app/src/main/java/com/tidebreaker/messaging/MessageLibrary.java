package com.tidebreaker.messaging;

import java.util.HashMap;
import java.util.Map;

/** Approved Customer Service templates*/

/**
 * Design pattern: Prototype.
 * Purpose: MessageLibrary clones approved message wording before customer-specific details are added.
 * Usage: Create a copy from MessageLibrary instead of editing a shared template.
 */
public final class MessageLibrary {
    public static final String BOOKING_CONFIRMED = "booking-confirmed";
    public static final String WEATHER_CHANGE = "weather-change";

    private static final String GREETING = "Hi {name}, thanks for riding with Tidebreaker!";
    private static final String SIGN_OFF = "See you in the water, the Tidebreaker crew";

    private final Map<String, MessageTemplate> approved = new HashMap<>();

    /** A library pre-loaded with standard messages. */
    public static MessageLibrary withStandardTemplates() {
        MessageLibrary library = new MessageLibrary();
        library.approve(BOOKING_CONFIRMED,
                new MessageTemplate("You're booked for {service}", GREETING, SIGN_OFF)
                        .addLine("Your spot for {service} on {slot} is confirmed.")
                        .addLine("Bring water and sunscreen, we'll bring the boards."));
        library.approve(WEATHER_CHANGE,
                new MessageTemplate("Change of plans for {service}", GREETING, SIGN_OFF)
                        .addLine("The ocean isn't safe for {service} on {slot}.")
                        .addLine("Reply to this message and we'll find you a new time."));
        return library;
    }

    public void approve(String key, MessageTemplate template) {
        approved.put(key, template.clone());
    }

    public MessageTemplate create(String key) {
        MessageTemplate template = approved.get(key);
        if (template == null) {
            throw new IllegalArgumentException("No approved template named " + key);
        }
        return template.clone();
    }
}
