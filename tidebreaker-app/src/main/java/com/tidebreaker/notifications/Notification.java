package com.tidebreaker.notifications;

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
