package com.example;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Event {
    private String name;
    private LocalDateTime dateTime;
    private String location;
    private final List<Task> tasks = new ArrayList<>();
    private final List<EBoardMember> attendingMembers = new ArrayList<>();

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

    public void addTask(Task task) {
        tasks.add(Objects.requireNonNull(task, "task"));
    }

    public void removeTask(Task task) {
        tasks.remove(Objects.requireNonNull(task, "task"));
    }

    public void confirmAttendance(EBoardMember member) {
        EBoardMember nonNullMember = Objects.requireNonNull(member, "member");
        if (!attendingMembers.contains(nonNullMember)) {
            attendingMembers.add(nonNullMember);
        }
    }

    public void removeAttendance(EBoardMember member) {
        attendingMembers.remove(Objects.requireNonNull(member, "member"));
    }

    public List<Task> getTasks() {
        return Collections.unmodifiableList(new ArrayList<>(tasks));
    }

    /**
     * Returns this event's tasks assigned to the specified member.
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

    public List<EBoardMember> getAttendingMembers() {
        return Collections.unmodifiableList(new ArrayList<>(attendingMembers));
    }

    public String getName() {
        return name;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getLocation() {
        return location;
    }
}
