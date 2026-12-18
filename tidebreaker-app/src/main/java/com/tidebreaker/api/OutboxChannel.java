package com.tidebreaker.api;

import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.DeliveryChannel;

import java.util.List;

final class OutboxChannel implements DeliveryChannel {
    record Notice(String customer, String channel, String subject, String body) {
    }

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
