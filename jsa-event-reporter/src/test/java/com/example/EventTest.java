package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class EventTest {
    @Test
    public void calculatesPercentageForPartiallyCompletedTasks() {
        Event event = createEvent();
        event.addTask(createTask("Reserve venue"));
        Task prepareAgenda = createTask("Prepare agenda");
        event.addTask(prepareAgenda);
        prepareAgenda.markComplete();

        assertEquals(50.0, event.getTaskCompletionPercentage(), 0.0);
    }

    @Test
    public void calculatesOneHundredPercentWhenAllTasksAreComplete() {
        Event event = createEvent();
        Task reserveVenue = createTask("Reserve venue");
        Task prepareAgenda = createTask("Prepare agenda");
        event.addTask(reserveVenue);
        event.addTask(prepareAgenda);
        reserveVenue.markComplete();
        prepareAgenda.markComplete();

        assertEquals(100.0, event.getTaskCompletionPercentage(), 0.0);
    }

    @Test
    public void calculatesZeroPercentWhenNoTasksAreComplete() {
        Event event = createEvent();
        event.addTask(createTask("Reserve venue"));
        event.addTask(createTask("Prepare agenda"));

        assertEquals(0.0, event.getTaskCompletionPercentage(), 0.0);
    }

    @Test
    public void calculatesZeroPercentWhenEventHasNoTasks() {
        Event event = createEvent();

        assertEquals(0.0, event.getTaskCompletionPercentage(), 0.0);
    }

    @Test
    public void storesDetailsAndManagesTasks() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 12, 15, 18, 30);
        Event event = new Event("Welcome Social", dateTime, "Student Union");
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        Task task = new Task("Reserve venue", member, dateTime.minusDays(2));

        assertEquals("Welcome Social", event.getName());
        assertEquals(dateTime, event.getDateTime());
        assertEquals("Student Union", event.getLocation());

        event.addTask(task);
        List<Task> taskSnapshot = event.getTasks();
        assertEquals(1, taskSnapshot.size());
        assertEquals(task, taskSnapshot.get(0));
        assertThrows(UnsupportedOperationException.class, () -> taskSnapshot.add(task));

        event.removeTask(task);
        event.removeTask(task);
        assertEquals(0, event.getTasks().size());
    }

    @Test
    public void updatesDetailsWithoutChangingTasksOrAttendance() {
        LocalDateTime originalDateTime = LocalDateTime.of(2026, 12, 15, 18, 30);
        Event event = new Event("Welcome Social", originalDateTime, "Student Union");
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        Task task = new Task("Reserve venue", member, originalDateTime.minusDays(2));
        event.addTask(task);
        event.confirmAttendance(member);
        LocalDateTime updatedDateTime = LocalDateTime.of(2026, 12, 20, 19, 0);

        event.updateDetails("Winter Social", updatedDateTime, "Community Center");

        assertEquals("Winter Social", event.getName());
        assertEquals(updatedDateTime, event.getDateTime());
        assertEquals("Community Center", event.getLocation());
        assertEquals(Collections.singletonList(task), event.getTasks());
        assertEquals(Collections.singletonList(member), event.getAttendingMembers());
    }

    @Test
    public void managesAttendanceWithoutDuplicates() {
        Event event = new Event("Welcome Social", LocalDateTime.of(2026, 12, 15, 18, 30), "Student Union");
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        List<EBoardMember> initialSnapshot = event.getAttendingMembers();

        event.confirmAttendance(member);
        event.confirmAttendance(member);
        assertEquals(1, event.getAttendingMembers().size());
        assertEquals(0, initialSnapshot.size());
        assertThrows(UnsupportedOperationException.class, () -> initialSnapshot.add(member));

        event.removeAttendance(member);
        event.removeAttendance(member);
        assertEquals(0, event.getAttendingMembers().size());
    }

    @Test
    public void rejectsNullValues() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 12, 15, 18, 30);
        Event event = new Event("Welcome Social", dateTime, "Student Union");
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        Task task = new Task("Reserve venue", member, dateTime);

        assertThrows(NullPointerException.class, () -> new Event(null, dateTime, "Student Union"));
        assertThrows(NullPointerException.class, () -> new Event("Welcome Social", null, "Student Union"));
        assertThrows(NullPointerException.class, () -> new Event("Welcome Social", dateTime, null));
        assertThrows(NullPointerException.class, () -> event.addTask(null));
        assertThrows(NullPointerException.class, () -> event.removeTask(null));
        assertThrows(NullPointerException.class, () -> event.confirmAttendance(null));
        assertThrows(NullPointerException.class, () -> event.removeAttendance(null));
    }

    private Event createEvent() {
        return new Event("Welcome Social", LocalDateTime.of(2026, 12, 15, 18, 30), "Student Union");
    }

    private Task createTask(String description) {
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        return new Task(description, member, LocalDateTime.of(2026, 12, 13, 18, 30));
    }
}
