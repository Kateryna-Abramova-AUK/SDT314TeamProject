package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: InstructorOnboarding lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
public final class InstructorOnboarding extends StaffOnboarding {
    private final String certification;

    public InstructorOnboarding(String certification) { this.certification = certification; }

    @Override protected String idPrefix() { return "INS"; }

    @Override protected StaffMember createStaffMember(String name, String staffId) {
        return new Instructor(name, staffId, certification);
    }
}
