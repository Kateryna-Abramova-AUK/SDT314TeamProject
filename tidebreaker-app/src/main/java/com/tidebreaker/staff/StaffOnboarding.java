package com.tidebreaker.staff;

import java.util.HashMap;
import java.util.Map;

public abstract class StaffOnboarding {
    // Previous approach: each onboarding object had its own counter (private int sequence).
    // Issue: the app creates a new onboarding object per person, so every new instructor
    //   started again at 1 and two instructors could both get INS-001.
    // Fix: one counter per role prefix, shared by all onboarding objects of that role.
    private static final Map<String, Integer> LAST_NUMBER = new HashMap<>();

    protected abstract String idPrefix();

    protected abstract StaffMember createStaffMember(String name, String staffId);

    public final StaffMember onboard(String name) {
        StaffMember member = createStaffMember(name, nextStaffId());
        System.out.println("Onboarded " + member.describe());
        member.clockIn();
        return member;
    }

    private String nextStaffId() {
        synchronized (LAST_NUMBER) {
            int number = LAST_NUMBER.merge(idPrefix(), 1, Integer::sum);
            return idPrefix() + "-" + String.format("%03d", number);
        }
    }
}
