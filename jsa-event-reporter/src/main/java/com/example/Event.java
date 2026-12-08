package com.example;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An event with its details, assigned tasks, and confirmed E-Board attendance.
 */
public class Event {
    private String name;
    private LocalDateTime dateTime;
    private String location;
    private final List<Task> tasks = new ArrayList<>();
    private final List<EBoardMember> attendingMembers = new ArrayList<>();

    /**
     * Creates an event with no tasks or confirmed attendees.
     *
     * @param name the event name
     * @param dateTime the event date and time
     * @param location the event location
     * @throws NullPointerException if any argument is {@code null}
     */
    public Event(String name, LocalDateTime dateTime, String location) {
        this.name = Objects.requireNonNull(name, "name");
        this.dateTime = Objects.requireNonNull(dateTime, "dateTime");
        this.location = Objects.requireNonNull(location, "location");
    }

    /**
     * Updates this event's details without changing its tasks or attendance.
     *
     * @param name the event name
     * @param dateTime the event date and time
     * @param location the event location
     * @throws NullPointerException if any argument is {@code null}
     */
    public void updateDetails(String name, LocalDateTime dateTime, String location) {
        String updatedName = Objects.requireNonNull(name, "name");
        LocalDateTime updatedDateTime = Objects.requireNonNull(dateTime, "dateTime");
        String updatedLocation = Objects.requireNonNull(location, "location");
        this.name = updatedName;
        this.dateTime = updatedDateTime;
        this.location = updatedLocation;
    }

    /**
     * Adds a task to this event.
     *
     * @param task the task to add
     * @throws NullPointerException if {@code task} is {@code null}
     */
    public void addTask(Task task) {
        tasks.add(Objects.requireNonNull(task, "task"));
    }

    /**
     * Removes a task if it is present in this event.
     *
     * @param task the task to remove
     * @throws NullPointerException if {@code task} is {@code null}
     */
    public void removeTask(Task task) {
        tasks.remove(Objects.requireNonNull(task, "task"));
    }

    /**
     * Confirms a member's attendance unless already confirmed.
     *
     * @param member the member attending the event
     * @throws NullPointerException if {@code member} is {@code null}
     */
    public void confirmAttendance(EBoardMember member) {
        EBoardMember nonNullMember = Objects.requireNonNull(member, "member");
        if (!attendingMembers.contains(nonNullMember)) {
            attendingMembers.add(nonNullMember);
        }
    }

    /**
     * Removes a member's attendance confirmation if present.
     *
     * @param member the member whose attendance is removed
     * @throws NullPointerException if {@code member} is {@code null}
     */
    public void removeAttendance(EBoardMember member) {
        attendingMembers.remove(Objects.requireNonNull(member, "member"));
    }

    /**
     * Returns an unmodifiable snapshot of this event's tasks.
     *
     * @return the tasks in event order
     */
    public List<Task> getTasks() {
        return Collections.unmodifiableList(new ArrayList<>(tasks));
    }

    /**
     * Returns an unmodifiable snapshot of this event's tasks assigned to the specified member.
     *
     * @param member the member whose tasks are requested
     * @return matching tasks in event order
     * @throws NullPointerException if {@code member} is {@code null}
     */
    public List<Task> getTasksAssignedTo(EBoardMember member) {
        EBoardMember nonNullMember = Objects.requireNonNull(member, "member");
        List<Task> assignedTasks = new ArrayList<>();
        for (Task task : tasks) {
            if (task.getAssignedMember().equals(nonNullMember)) {
                assignedTasks.add(task);
            }
        }
        return Collections.unmodifiableList(assignedTasks);
    }

    /**
     * Returns the percentage of this event's tasks that are complete.
     *
     * @return the completion percentage, or {@code 0.0} if there are no tasks
     */
    public double getTaskCompletionPercentage() {
        if (tasks.isEmpty()) {
            return 0.0;
        }

        long completedTaskCount = tasks.stream().filter(Task::isCompleted).count();
        return completedTaskCount * 100.0 / tasks.size();
    }

    /**
     * Returns an unmodifiable snapshot of the members whose attendance is confirmed.
     *
     * @return the attending members in confirmation order
     */
    public List<EBoardMember> getAttendingMembers() {
        return Collections.unmodifiableList(new ArrayList<>(attendingMembers));
    }

    /**
     * Returns the event name.
     *
     * @return the current name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the event date and time.
     *
     * @return the current date and time
     */
    public LocalDateTime getDateTime() {
        return dateTime;
    }

    /**
     * Returns the event location.
     *
     * @return the current location
     */
    public String getLocation() {
        return location;
    }
}
