package com.tidebreaker.staff;

final class AssistantInstructor extends StaffMember {
    AssistantInstructor(String name, String staffId) {
        super(name, staffId);
    }

    @Override
    public void startShift() {
        System.out.println(name + " is assisting the instructor");
    }

    @Override
    public String describe() {
        return staffId + " Assistant Instructor " + name;
    }
}
