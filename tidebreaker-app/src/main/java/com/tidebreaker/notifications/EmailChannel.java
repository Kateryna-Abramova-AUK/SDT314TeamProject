package com.tidebreaker.notifications;

public final class EmailChannel implements DeliveryChannel {
    @Override
    public void deliver(Contact recipient, String subject, String body) {
        System.out.println("[Email to " + recipient.email() + "]");
        System.out.println("Subject: " + subject);
        System.out.println(body);
    }
}
