package com.tidebreaker.notifications;

public record Contact(String name, String email, String phone, DeliveryChannel preferredChannel) {
}
