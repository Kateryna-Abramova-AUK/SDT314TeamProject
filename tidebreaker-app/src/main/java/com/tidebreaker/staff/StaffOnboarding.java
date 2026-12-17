package com.tidebreaker.staff;

import java.util.HashMap;
import java.util.Map;


/**
 * Design pattern: Factory Method.
 * Purpose: StaffOnboarding lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
public abstract class StaffOnboarding {
    // Share the sequence across onboarding instances so staff IDs stay unique within each role.
    private static final Map<String, Integer> LAST_ID_NUMBER_BY_ROLE = new HashMap<>();

    protected abstract String idPrefix();

    protected abstract StaffMember createStaffMember(String name, String staffId);

    public final StaffMember onboard(String name) {
        StaffMember member = createStaffMember(name, nextStaffId());
        System.out.println("Onboarded " + member.describe());
        member.clockIn();
        return member;
    }

    private String nextStaffId() {
        String rolePrefix = idPrefix();
        synchronized (LAST_ID_NUMBER_BY_ROLE) {
            int idNumber = LAST_ID_NUMBER_BY_ROLE.merge(rolePrefix, 1, Integer::sum);
            return rolePrefix + "-" + String.format("%03d", idNumber);
        }
    }
}
