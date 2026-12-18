package com.tidebreaker.staff;

public final class AssistantOnboarding extends StaffOnboarding {
    @Override
    protected String idPrefix() {
        return "AST";
    }

    @Override
    protected StaffMember createStaffMember(String name, String staffId) {
        return new AssistantInstructor(name, staffId);
    }
}
