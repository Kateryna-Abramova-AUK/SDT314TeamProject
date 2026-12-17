package com.tidebreaker.notifications;

import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.messaging.MessageTemplate;


/**
 * Design pattern: Bridge.
 * Purpose: BookingNotice separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public final class BookingNotice extends Notification {
    private final Confirmation confirmation;
    private final MessageTemplate template;

    public BookingNotice(Confirmation confirmation, MessageLibrary messages, DeliveryChannel channel) {
        super(channel);
        this.confirmation = confirmation;
        this.template = messages.create(MessageLibrary.BOOKING_CONFIRMED)
                .addLine("Booking reference: " + confirmation.id());
    }

    @Override protected String subject() { return template.renderSubject(confirmation.messageValues()); }
    @Override protected String body()    { return template.renderBody(confirmation.messageValues()); }
}
