package com.tidebreaker.staff;

public final class LifeguardOnboarding extends StaffOnboarding {
    private final String certification;

    public LifeguardOnboarding(String certification) {
        this.certification = certification;
    }

    @Override
    protected String idPrefix() {
        return "LFG";
    }

    @Override
    protected StaffMember createStaffMember(String name, String staffId) {
        return new Lifeguard(name, staffId, certification);
    }
}
