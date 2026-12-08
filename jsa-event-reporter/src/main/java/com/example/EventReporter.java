package com.example;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Maintains the application's events and E-Board members and creates event summaries.
 */
public class EventReporter {
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final List<Event> events = new ArrayList<>();
    private final List<EBoardMember> members = new ArrayList<>();

    /**
     * Creates an empty event reporter.
     */
    public EventReporter() {
    }

    /**
     * Adds an event to this reporter.
     *
     * @param event the event to add
     * @throws NullPointerException if {@code event} is {@code null}
     */
    public void addEvent(Event event) {
        events.add(Objects.requireNonNull(event, "event"));
    }

    /**
     * Removes an event if it is present in this reporter.
     *
     * @param event the event to remove
     * @throws NullPointerException if {@code event} is {@code null}
     */
    public void removeEvent(Event event) {
        events.remove(Objects.requireNonNull(event, "event"));
    }

    /**
     * Adds a member unless that member is already present.
     *
     * @param member the member to add
     * @throws NullPointerException if {@code member} is {@code null}
     */
    public void addMember(EBoardMember member) {
        EBoardMember nonNullMember = Objects.requireNonNull(member, "member");
        if (!members.contains(nonNullMember)) {
            members.add(nonNullMember);
        }
    }

    /**
     * Returns an unmodifiable snapshot of this reporter's events.
     *
     * @return the registered events in insertion order
     */
    public List<Event> getEvents() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }

    /**
     * Returns an unmodifiable snapshot of this reporter's members.
     *
     * @return the registered members in insertion order
     */
    public List<EBoardMember> getMembers() {
        return Collections.unmodifiableList(new ArrayList<>(members));
    }

    /**
     * Creates a text summary of an event, including its details, attendees, and tasks.
     *
     * @param event the event to summarize
     * @return the formatted event summary
     * @throws NullPointerException if {@code event} is {@code null}
     */
    public String generateSummary(Event event) {
        Event nonNullEvent = Objects.requireNonNull(event, "event");
        StringBuilder summary = new StringBuilder();
        summary.append("Event: ").append(nonNullEvent.getName()).append('\n')
                .append("Date and time: ")
                .append(nonNullEvent.getDateTime().format(DATE_TIME_FORMAT)).append('\n')
                .append("Location: ").append(nonNullEvent.getLocation()).append('\n')
                .append("Attending members:\n");

        List<EBoardMember> attendees = nonNullEvent.getAttendingMembers();
        if (attendees.isEmpty()) {
            summary.append("  None\n");
        } else {
            for (EBoardMember member : attendees) {
                summary.append("  - ").append(member.getName())
                        .append(" (").append(member.getPosition())
                        .append(", ").append(member.getEmail()).append(")\n");
            }
        }

        summary.append("Tasks:\n");
        List<Task> tasks = nonNullEvent.getTasks();
        if (tasks.isEmpty()) {
            summary.append("  None\n");
        } else {
            for (Task task : tasks) {
                summary.append("  - ").append(task.getDescription())
                        .append(" | Assigned to: ").append(task.getAssignedMember().getName())
                        .append(" | Deadline: ").append(task.getDeadline().format(DATE_TIME_FORMAT))
                        .append(" | Status: ").append(task.isCompleted() ? "Complete" : "Incomplete")
                        .append('\n');
            }
        }

        return summary.toString();
    }
}
