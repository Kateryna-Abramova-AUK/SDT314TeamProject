package com.tidebreaker.staff;


/**
 * Design pattern: Factory Method.
 * Purpose: StaffMember lets onboarding subclasses decide which staff implementation to construct.
 * Usage: Use the onboarding subclass for a role and keep staff construction behind StaffMember.
 */
public abstract class StaffMember {
    protected final String name;
    protected final String staffId;

    StaffMember(String name, String staffId) {
        this.name = name;
        this.staffId = staffId;
    }

    public String name()    { return name; }

    public void clockIn() { System.out.println(name + " clocked in"); }
    public abstract String describe();
    public abstract void startShift();
}
