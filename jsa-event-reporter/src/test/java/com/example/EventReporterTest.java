package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.Test;

public class EventReporterTest {
    @Test
    public void managesEventsAndMembers() {
        EventReporter reporter = new EventReporter();
        Event event = new Event("Welcome Social", LocalDateTime.of(2026, 12, 15, 18, 30), "Student Union");
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        List<Event> initialEvents = reporter.getEvents();

        reporter.addEvent(event);
        reporter.addMember(member);
        reporter.addMember(member);

        assertEquals(1, reporter.getEvents().size());
        assertEquals(event, reporter.getEvents().get(0));
        assertEquals(0, initialEvents.size());
        assertThrows(UnsupportedOperationException.class, () -> initialEvents.add(event));
        assertEquals(1, reporter.getMembers().size());
        assertEquals(member, reporter.getMembers().get(0));
        assertThrows(UnsupportedOperationException.class, () -> reporter.getMembers().clear());

        reporter.removeEvent(event);
        reporter.removeEvent(event);
        assertEquals(0, reporter.getEvents().size());
    }

    @Test
    public void summarizesEmptyAndPopulatedEvents() {
        EventReporter reporter = new EventReporter();
        LocalDateTime eventDateTime = LocalDateTime.of(2026, 12, 15, 18, 30);
        Event event = new Event("Welcome Social", eventDateTime, "Student Union");
        String emptySummary = reporter.generateSummary(event);

        assertTrue(emptySummary.contains("Date and time: 2026-12-15 18:30"));
        assertTrue(emptySummary.contains("Attending members:\n  None\n"));
        assertTrue(emptySummary.contains("Tasks:\n  None\n"));

        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        Task task = new Task("Reserve venue", member, eventDateTime.minusDays(2));
        Task openTask = new Task("Prepare agenda", member, eventDateTime.minusDays(1));
        event.confirmAttendance(member);
        event.addTask(task);
        event.addTask(openTask);
        task.markComplete();

        String summary = reporter.generateSummary(event);
        assertTrue(summary.contains("  - Alex Johnson (President, alex@example.com)\n"));
        assertTrue(summary.contains("  - Reserve venue | Assigned to: Alex Johnson"
                + " | Deadline: 2026-12-13 18:30 | Status: Complete\n"));
        assertTrue(summary.contains("  - Prepare agenda | Assigned to: Alex Johnson"
                + " | Deadline: 2026-12-14 18:30 | Status: Incomplete\n"));
    }

    @Test
    public void rejectsNullValues() {
        EventReporter reporter = new EventReporter();
        Event event = new Event("Welcome Social", LocalDateTime.of(2026, 12, 15, 18, 30), "Student Union");

        assertThrows(NullPointerException.class, () -> reporter.addEvent(null));
        assertThrows(NullPointerException.class, () -> reporter.removeEvent(null));
        assertThrows(NullPointerException.class, () -> reporter.addMember(null));
        assertThrows(NullPointerException.class, () -> reporter.generateSummary(null));

        assertTrue(reporter.getEvents().isEmpty());
        assertTrue(reporter.getMembers().isEmpty());
        assertTrue(reporter.generateSummary(event).contains("Event: Welcome Social"));
    }
}
