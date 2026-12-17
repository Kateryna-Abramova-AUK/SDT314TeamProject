package com.tidebreaker.notifications;


/**
 * Design pattern: Bridge.
 * Purpose: SmsChannel separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public final class SmsChannel implements DeliveryChannel {
    private static final int MAX_LENGTH = 160;

    @Override public void deliver(Contact recipient, String subject, String body) {
        String text = subject + ": " + body.replaceAll("\\s*\\n\\s*", " ");
        if (text.length() > MAX_LENGTH) {
            text = text.substring(0, MAX_LENGTH - 3) + "...";
        }
        System.out.println("[SMS to " + recipient.phone() + "] " + text);
    }
}
