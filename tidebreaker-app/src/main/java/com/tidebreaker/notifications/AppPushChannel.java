package com.tidebreaker.notifications;

public final class AppPushChannel implements DeliveryChannel {
    @Override public void deliver(Contact recipient, String subject, String body) {
        String[] lines = body.split("\n");
        String preview = lines.length > 1 ? lines[1].trim() : lines[0];   // skip the greeting
        System.out.println("[App push to " + recipient.name() + "] " + subject + " | " + preview);
    }
}
