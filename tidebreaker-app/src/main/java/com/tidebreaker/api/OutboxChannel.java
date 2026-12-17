package com.tidebreaker.api;

import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.DeliveryChannel;
import java.util.List;

/**
 * Simulated delivery for the local application: instead of sending an email, SMS or push message,
 * the notice is kept in an outbox the customer can read on the My Bookings page.
 * A further implementor on the delivery side of the Notification/DeliveryChannel bridge.
 */

/**
 * Design pattern: Layered Architecture.
 * Purpose: OutboxChannel defines application-service and infrastructure-facing boundaries for the web API.
 * Usage: Use SurfSchoolService for workflows and keep transport-independent JSON/catalog behavior separate.
 */
final class OutboxChannel implements DeliveryChannel {
    /** What was sent and to whom. The email address or phone number is deliberately not kept: notices are public. */
    record Notice(String customer, String channel, String subject, String body) { }

    private final String label;
    private final List<Notice> outbox;

    OutboxChannel(String label, List<Notice> outbox) {
        this.label = label;
        this.outbox = outbox;
    }

    @Override
    public void deliver(Contact recipient, String subject, String body) {
        outbox.add(new Notice(recipient.name(), label, subject, body));
    }
}
