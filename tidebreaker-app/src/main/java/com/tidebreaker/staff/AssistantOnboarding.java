package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: AssistantOnboarding lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
public final class AssistantOnboarding extends StaffOnboarding {
    @Override protected String idPrefix() { return "AST"; }

    @Override protected StaffMember createStaffMember(String name, String staffId) {
        return new AssistantInstructor(name, staffId);
    }
}
