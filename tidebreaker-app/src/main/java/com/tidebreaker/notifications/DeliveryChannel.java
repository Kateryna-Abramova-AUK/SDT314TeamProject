package com.tidebreaker.notifications;


/**
 * Design pattern: Bridge.
 * Purpose: DeliveryChannel separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public interface DeliveryChannel {
    void deliver(Contact recipient, String subject, String body);
}
