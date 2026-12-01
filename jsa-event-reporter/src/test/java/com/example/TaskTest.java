package com.example;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import org.junit.Test;

public class TaskTest {
    @Test
    public void incompleteTaskPastDeadlineIsOverdue() {
        Task task = createTaskWithDeadline(LocalDateTime.now().minusDays(1));

        assertTrue(task.isOverdue());
    }

    @Test
    public void completedTaskIsNotOverdue() {
        Task task = createTaskWithDeadline(LocalDateTime.now().minusDays(1));
        task.markComplete();

        assertFalse(task.isOverdue());
    }

    @Test
    public void taskWithFutureDeadlineIsNotOverdue() {
        Task task = createTaskWithDeadline(LocalDateTime.now().plusDays(1));

        assertFalse(task.isOverdue());
    }

    private Task createTaskWithDeadline(LocalDateTime deadline) {
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        return new Task("Reserve venue", member, deadline);
    }
}
