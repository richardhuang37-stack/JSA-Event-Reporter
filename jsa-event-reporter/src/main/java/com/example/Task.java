package com.example;

import java.time.LocalDateTime;
import java.util.Objects;

public class Task {
    private String description;
    private EBoardMember assignedMember;
    private LocalDateTime deadline;
    private boolean completed;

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

    public void markComplete() {
        completed = true;
    }

    public void markIncomplete() {
        completed = false;
    }

    public boolean isCompleted() {
        return completed;
    }

    /**
     * Returns whether this task is incomplete and its deadline has passed.
     *
     * @return {@code true} if the task is incomplete and overdue
     */
    public boolean isOverdue() {
        return !completed && deadline.isBefore(LocalDateTime.now());
    }

    public EBoardMember getAssignedMember() {
        return assignedMember;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }
}
