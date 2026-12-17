package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;


/**
 * Design pattern: Client-Server.
 * Purpose: BookingApi separates the caller-facing booking contract from the server implementation.
 * Usage: Call the API through BookingClient or implement it for a new server transport.
 */
public interface BookingApi {
    void openSlot(String service, String slot, int capacity);
    BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot);
}
