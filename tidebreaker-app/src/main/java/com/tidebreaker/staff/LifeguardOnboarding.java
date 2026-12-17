package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: LifeguardOnboarding lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
public final class LifeguardOnboarding extends StaffOnboarding {
    private final String certification;

    public LifeguardOnboarding(String certification) { this.certification = certification; }

    @Override protected String idPrefix() { return "LFG"; }

    @Override protected StaffMember createStaffMember(String name, String staffId) {
        return new Lifeguard(name, staffId, certification);
    }
}
