package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;

public interface BookingApi {
    void openSlot(String service, String slot, int capacity);

    BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot);
}
