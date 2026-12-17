package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: Lifeguard lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
final class Lifeguard extends StaffMember {
    private final String certification;

    Lifeguard(String name, String staffId, String certification) {
        super(name, staffId);
        this.certification = certification;
    }

    @Override public void startShift() { System.out.println(name + " is watching the lineup"); }
    @Override public String describe() { return staffId + " Lifeguard " + name + " (" + certification + ")"; }
}
