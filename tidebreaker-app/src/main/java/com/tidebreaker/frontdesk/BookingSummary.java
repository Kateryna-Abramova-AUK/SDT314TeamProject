package com.tidebreaker.frontdesk;

import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.rental.RentalOrder;

public record BookingSummary(Contact customer, SkillLevel level, Confirmation confirmation, String boardId,
                             RentalOrder rentalOrder) { }
