package com.tidebreaker.notifications;

import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.messaging.MessageTemplate;
import com.tidebreaker.weather.SurfReport;

/** Urgent cancellation: marked as urgent and states the conditions that caused it. */

/**
 * Design pattern: Bridge.
 * Purpose: WeatherAlert separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public final class WeatherAlert extends Notification {
    private final Confirmation confirmation;
    private final MessageTemplate template;

    public WeatherAlert(Confirmation confirmation, SurfReport report, MessageLibrary messages,
                        DeliveryChannel channel) {
        super(channel);
        this.confirmation = confirmation;
        this.template = messages.create(MessageLibrary.WEATHER_CHANGE)
                .addLine("Current conditions at " + report + ".")
                .addLine("Booking " + confirmation.id() + " is cancelled and fully refundable.");
    }

    @Override protected String subject() {
        return "URGENT - " + template.renderSubject(confirmation.messageValues());
    }

    @Override protected String body() { return template.renderBody(confirmation.messageValues()); }
}
