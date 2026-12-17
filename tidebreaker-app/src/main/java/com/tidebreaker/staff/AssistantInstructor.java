package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: AssistantInstructor lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
final class AssistantInstructor extends StaffMember {
    AssistantInstructor(String name, String staffId) { super(name, staffId); }

    @Override public void startShift() { System.out.println(name + " is assisting the instructor"); }
    @Override public String describe() { return staffId + " Assistant Instructor " + name; }
}
