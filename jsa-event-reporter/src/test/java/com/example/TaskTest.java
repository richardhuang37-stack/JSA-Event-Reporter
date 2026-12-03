package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import org.junit.Test;

public class TaskTest {
    @Test
    public void storesDetailsAndCanBeMarkedComplete() {
        EBoardMember member = new EBoardMember("Morgan Lee", "Secretary", "morgan@example.com");
        LocalDateTime deadline = LocalDateTime.of(2026, 12, 15, 17, 0);
        Task task = new Task("Prepare agenda", member, deadline);

        assertEquals("Prepare agenda", task.getDescription());
        assertEquals(member, task.getAssignedMember());
        assertEquals(deadline, task.getDeadline());
        assertFalse(task.isCompleted());

        task.markComplete();
        task.markComplete();
        assertTrue(task.isCompleted());
    }

    @Test
    public void updatesDetailsWithoutChangingCompletionStatus() {
        EBoardMember originalMember = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        EBoardMember updatedMember = new EBoardMember("Morgan Lee", "Secretary", "morgan@example.com");
        LocalDateTime originalDeadline = LocalDateTime.of(2026, 12, 15, 17, 0);
        LocalDateTime updatedDeadline = LocalDateTime.of(2026, 12, 18, 9, 30);
        Task task = new Task("Reserve venue", originalMember, originalDeadline);
        task.markComplete();

        task.updateDetails("Book venue", updatedMember, updatedDeadline);

        assertEquals("Book venue", task.getDescription());
        assertEquals(updatedMember, task.getAssignedMember());
        assertEquals(updatedDeadline, task.getDeadline());
        assertTrue(task.isCompleted());
    }

    @Test
    public void rejectsNullDetails() {
        EBoardMember member = new EBoardMember("Morgan Lee", "Secretary", "morgan@example.com");
        LocalDateTime deadline = LocalDateTime.of(2026, 12, 15, 17, 0);

        assertThrows(NullPointerException.class, () -> new Task(null, member, deadline));
        assertThrows(NullPointerException.class, () -> new Task("Prepare agenda", null, deadline));
        assertThrows(NullPointerException.class, () -> new Task("Prepare agenda", member, null));
    }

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
    public void markingCompletedOverdueTaskIncompleteMakesItOverdueAgain() {
        Task task = createTaskWithDeadline(LocalDateTime.now().minusDays(1));
        task.markComplete();
        assertFalse(task.isOverdue());

        task.markIncomplete();

        assertFalse(task.isCompleted());
        assertTrue(task.isOverdue());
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
