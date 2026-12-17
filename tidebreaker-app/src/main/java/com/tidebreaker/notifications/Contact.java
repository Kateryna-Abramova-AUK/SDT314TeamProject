package com.tidebreaker.notifications;


/**
 * Design pattern: Bridge.
 * Purpose: Contact separates message abstractions from independently selected delivery implementations.
 * Usage: Combine a BookingNotice or WeatherAlert with any DeliveryChannel at runtime.
 */
public record Contact(String name, String email, String phone, DeliveryChannel preferredChannel) { }
