package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class EventTaskFilteringTest {
    @Test
    public void returnsAllTasksAssignedToSpecifiedMember() {
        Event event = createEvent();
        EBoardMember member = createMember("Alex Johnson");
        EBoardMember otherMember = createMember("Morgan Lee");
        Task firstTask = createTask("Reserve venue", member);
        Task otherTask = createTask("Book equipment", otherMember);
        Task secondTask = createTask("Prepare agenda", member);
        event.addTask(firstTask);
        event.addTask(otherTask);
        event.addTask(secondTask);

        assertEquals(Arrays.asList(firstTask, secondTask), event.getTasksAssignedTo(member));
    }

    @Test
    public void excludesTasksAssignedToOtherMembers() {
        Event event = createEvent();
        EBoardMember member = createMember("Alex Johnson");
        EBoardMember otherMember = createMember("Morgan Lee");
        Task memberTask = createTask("Reserve venue", member);
        event.addTask(memberTask);
        event.addTask(createTask("Book equipment", otherMember));

        assertEquals(Collections.singletonList(memberTask), event.getTasksAssignedTo(member));
    }

    @Test
    public void returnsEmptyWhenMemberHasNoAssignedTasks() {
        Event event = createEvent();
        event.addTask(createTask("Book equipment", createMember("Morgan Lee")));

        assertTrue(event.getTasksAssignedTo(createMember("Alex Johnson")).isEmpty());
    }

    @Test
    public void returnsEmptyWhenEventHasNoTasks() {
        Event event = createEvent();

        assertTrue(event.getTasksAssignedTo(createMember("Alex Johnson")).isEmpty());
    }

    private Event createEvent() {
        return new Event("Welcome Social", LocalDateTime.of(2026, 12, 15, 18, 30), "Student Union");
    }

    private EBoardMember createMember(String name) {
        return new EBoardMember(name, "E-Board Member", name.toLowerCase().replace(' ', '.') + "@example.com");
    }

    private Task createTask(String description, EBoardMember member) {
        return new Task(description, member, LocalDateTime.of(2026, 12, 13, 18, 30));
    }
}
