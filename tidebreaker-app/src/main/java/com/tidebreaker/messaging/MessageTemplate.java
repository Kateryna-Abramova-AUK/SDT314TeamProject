package com.tidebreaker.messaging;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


/**
 * Design pattern: Prototype.
 * Purpose: MessageTemplate clones approved message wording before customer-specific details are added.
 * Usage: Create a copy from MessageLibrary instead of editing a shared template.
 */
public final class MessageTemplate implements Cloneable {
    private final String subject;
    private final String greeting;
    private final String signOff;
    private List<String> lines = new ArrayList<>();

    public MessageTemplate(String subject, String greeting, String signOff) {
        this.subject = subject;
        this.greeting = greeting;
        this.signOff = signOff;
    }

    public MessageTemplate addLine(String line) { this.lines.add(line); return this; }

    @Override public MessageTemplate clone() {
        try {
            MessageTemplate copy = (MessageTemplate) super.clone();
            copy.lines = new ArrayList<>(this.lines);
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public String renderSubject(Map<String, String> values) {
        return fill(subject, values);
    }

    public String renderBody(Map<String, String> values) {
        StringBuilder sb = new StringBuilder(greeting).append('\n');
        for (String line : lines) {
            sb.append("  ").append(line).append('\n');
        }
        return fill(sb.append(signOff).toString(), values);
    }

    private static String fill(String text, Map<String, String> values) {
        for (Map.Entry<String, String> value : values.entrySet()) {
            text = text.replace("{" + value.getKey() + "}", value.getValue());
        }
        return text;
    }
}
