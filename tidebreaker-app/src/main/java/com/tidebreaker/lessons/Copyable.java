package com.tidebreaker.lessons;


/**
 * Design pattern: Prototype.
 * Purpose: Copyable creates independent lesson-plan copies from approved templates.
 * Usage: Register one master plan and create a fresh copy for each session.
 */
public interface Copyable<T> {
    T copy();
}
