package com.tidebreaker.notifications;

import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.messaging.MessageTemplate;

public final class BookingNotice extends Notification {
    private final Confirmation confirmation;
    private final MessageTemplate template;

    public BookingNotice(Confirmation confirmation, MessageLibrary messages, DeliveryChannel channel) {
        super(channel);
        this.confirmation = confirmation;
        this.template = messages.create(MessageLibrary.BOOKING_CONFIRMED)
                .addLine("Booking reference: " + confirmation.id());
    }

    @Override
    protected String subject() {
        return template.renderSubject(confirmation.messageValues());
    }

    @Override
    protected String body() {
        return template.renderBody(confirmation.messageValues());
    }
}
