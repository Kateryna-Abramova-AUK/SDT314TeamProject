package com.tidebreaker.notifications;


/**
 * Design pattern: Bridge.
 * Purpose: Notification separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public abstract class Notification {
    protected final DeliveryChannel channel;

    protected Notification(DeliveryChannel channel) {
        this.channel = channel;
    }

    public final void sendTo(Contact recipient) {
        channel.deliver(recipient, subject(), body());
    }

    protected abstract String subject();
    protected abstract String body();
}
