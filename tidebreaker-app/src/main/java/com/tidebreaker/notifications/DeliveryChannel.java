package com.tidebreaker.notifications;

public interface DeliveryChannel {
    void deliver(Contact recipient, String subject, String body);
}
