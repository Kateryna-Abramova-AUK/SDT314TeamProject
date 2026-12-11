package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.booking.Confirmation;

public interface BookingApi {
    void openSlot(String service, String slot, int capacity);
    Confirmation book(String customer, String service, String slot);
}
