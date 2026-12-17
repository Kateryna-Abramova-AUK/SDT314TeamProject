package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: Instructor lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
final class Instructor extends StaffMember {
    private final String certification;

    Instructor(String name, String staffId, String certification) {
        super(name, staffId);
        this.certification = certification;
    }

    @Override public void startShift() { System.out.println(name + " is teaching a lesson"); }
    @Override public String describe() { return staffId + " Instructor " + name + " (" + certification + ")"; }
}
