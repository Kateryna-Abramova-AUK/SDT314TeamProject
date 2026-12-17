package com.tidebreaker.notifications;


/**
 * Design pattern: Bridge.
 * Purpose: EmailChannel separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public final class EmailChannel implements DeliveryChannel {
    @Override public void deliver(Contact recipient, String subject, String body) {
        System.out.println("[Email to " + recipient.email() + "]");
        System.out.println("Subject: " + subject);
        System.out.println(body);
    }
}
