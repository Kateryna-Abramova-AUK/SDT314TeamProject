package com.tidebreaker.staff;

public final class InstructorOnboarding extends StaffOnboarding {
    private final String certification;

    public InstructorOnboarding(String certification) {
        this.certification = certification;
    }

    @Override
    protected String idPrefix() {
        return "INS";
    }

    @Override
    protected StaffMember createStaffMember(String name, String staffId) {
        return new Instructor(name, staffId, certification);
    }
}
