package com.example;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A task assigned to an E-Board member, with a deadline and completion status.
 */
public class Task {
    private String description;
    private EBoardMember assignedMember;
    private LocalDateTime deadline;
    private boolean completed;

    /**
     * Creates an incomplete task.
     *
     * @param description the task description
     * @param assignedMember the member responsible for the task
     * @param deadline the task deadline
     * @throws NullPointerException if any argument is {@code null}
     */
    public Task(String description, EBoardMember assignedMember, LocalDateTime deadline) {
        this.description = Objects.requireNonNull(description, "description");
        this.assignedMember = Objects.requireNonNull(assignedMember, "assignedMember");
        this.deadline = Objects.requireNonNull(deadline, "deadline");
    }

    /**
     * Updates this task's details while preserving its completion status.
     *
     * @param description the task description
     * @param assignedMember the assigned E-Board member
     * @param deadline the task deadline
     * @throws NullPointerException if any argument is {@code null}
     */
    public void updateDetails(String description, EBoardMember assignedMember, LocalDateTime deadline) {
        String updatedDescription = Objects.requireNonNull(description, "description");
        EBoardMember updatedAssignedMember = Objects.requireNonNull(assignedMember, "assignedMember");
        LocalDateTime updatedDeadline = Objects.requireNonNull(deadline, "deadline");
        this.description = updatedDescription;
        this.assignedMember = updatedAssignedMember;
        this.deadline = updatedDeadline;
    }

    /**
     * Marks this task complete.
     */
    public void markComplete() {
        completed = true;
    }

    /**
     * Marks this task incomplete.
     */
    public void markIncomplete() {
        completed = false;
    }

    /**
     * Returns whether this task is complete.
     *
     * @return {@code true} if the task is complete
     */
    public boolean isCompleted() {
        return completed;
    }

    /**
     * Returns whether this task is incomplete and its deadline is strictly before the current time.
     *
     * @return {@code true} if the task is incomplete and overdue
     */
    public boolean isOverdue() {
        return !completed && deadline.isBefore(LocalDateTime.now());
    }

    /**
     * Returns the member assigned to this task.
     *
     * @return the assigned member
     */
    public EBoardMember getAssignedMember() {
        return assignedMember;
    }

    /**
     * Returns the task description.
     *
     * @return the current description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns the task deadline.
     *
     * @return the current deadline
     */
    public LocalDateTime getDeadline() {
        return deadline;
    }
}
