package com.tidebreaker.frontdesk;

import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;

public record BookingSummary(Contact customer, SkillLevel level, Confirmation confirmation, String boardId) { }
