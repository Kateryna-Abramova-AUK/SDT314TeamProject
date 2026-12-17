package com.tidebreaker.frontdesk;

import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.rental.RentalOrder;


/**
 * Design pattern: Facade.
 * Purpose: BookingSummary returns a compact result from the front-desk booking workflow.
 * Usage: Pass this summary to UI or client code instead of exposing all coordinated subsystems.
 */
public record BookingSummary(Contact customer, SkillLevel level, Confirmation confirmation, String boardId,
                             RentalOrder rentalOrder) { }
