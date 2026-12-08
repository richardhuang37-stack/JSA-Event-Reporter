package com.example;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Persists event reporter data as versioned JSON in a local file.
 */
public final class EventReporterStore {
    private static final int FORMAT_VERSION = 1;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final Path dataFile;
    private boolean writesBlocked;

    /**
     * Creates a store at {@link #defaultDataFile()}.
     */
    public EventReporterStore() {
        this(defaultDataFile());
    }

    /**
     * Creates a store that reads and writes the specified file.
     *
     * @param dataFile the path of the JSON data file
     * @throws NullPointerException if {@code dataFile} is {@code null}
     */
    public EventReporterStore(Path dataFile) {
        this.dataFile = Objects.requireNonNull(dataFile, "dataFile").toAbsolutePath();
    }

    /**
     * Returns the default JSON data file in the application's working directory.
     *
     * @return the path to the local JSON data file
     */
    public static Path defaultDataFile() {
        return Path.of(System.getProperty("user.dir"), ".jsa-event-reporter", "data.json");
    }

    /**
     * Loads and validates saved data without modifying the file. If no file exists, no
     * snapshot is returned. A read or validation failure blocks subsequent saves through
     * this store instance to protect the existing data.
     *
     * @return the saved records, or an empty optional if no save file exists
     * @throws IOException if the file is unreadable, malformed, or unsupported
     */
    public Optional<Snapshot> load() throws IOException {
        if (!Files.exists(dataFile)) {
            return Optional.empty();
        }

        try {
            return Optional.of(readSnapshot());
        } catch (IOException exception) {
            writesBlocked = true;
            throw new IOException("Could not load saved data from " + dataFile
                    + ". The existing file was left unchanged.", exception);
        }
    }

    /**
     * Saves all reporter records, creating parent directories as needed. The write is staged
     * in the same directory and then moved into place so an interrupted write does not
     * truncate the previous save.
     *
     * @param reporter the reporter whose data should be saved
     * @throws NullPointerException if {@code reporter} is {@code null}
     * @throws IOException if the file cannot be saved, existing data is invalid, or saving
     *         has been blocked after a failed load
     */
    public void save(EventReporter reporter) throws IOException {
        Objects.requireNonNull(reporter, "reporter");
        if (writesBlocked) {
            throw new IOException("Saving is blocked because the existing data file could not be loaded.");
        }
        if (Files.exists(dataFile)) {
            load();
        }

        Path parent = dataFile.getParent();
        Files.createDirectories(parent);
        Path temporaryFile = Files.createTempFile(parent, "jsa-event-reporter-", ".tmp");
        try {
            JSON.writerWithDefaultPrettyPrinter().writeValue(temporaryFile.toFile(), toJson(reporter));
            try {
                Files.move(temporaryFile, dataFile,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private Snapshot readSnapshot() throws IOException {
        JsonNode root = JSON.readTree(dataFile.toFile());
        if (root == null || !root.isObject()) {
            throw new IOException("The save file must contain a JSON object.");
        }
        int version = requiredIntField(root, "version");
        if (version != FORMAT_VERSION) {
            throw new IOException("Unsupported save file version: " + version);
        }

        Map<Integer, EBoardMember> membersById = new LinkedHashMap<>();
        List<EBoardMember> members = new ArrayList<>();
        for (JsonNode memberNode : requiredArray(root, "members")) {
            requireObject(memberNode, "member");
            int id = requiredIntField(memberNode, "id");
            if (membersById.containsKey(id)) {
                throw new IOException("Duplicate member id: " + id);
            }
            EBoardMember member = new EBoardMember(
                    requiredText(memberNode, "name"),
                    requiredText(memberNode, "position"),
                    requiredText(memberNode, "email"));
            membersById.put(id, member);
            members.add(member);
        }

        List<Event> events = new ArrayList<>();
        for (JsonNode eventNode : requiredArray(root, "events")) {
            requireObject(eventNode, "event");
            Event event = new Event(
                    requiredText(eventNode, "name"),
                    requiredDateTime(eventNode, "dateTime"),
                    requiredText(eventNode, "location"));

            for (JsonNode memberIdNode : requiredArray(eventNode, "attendingMemberIds")) {
                event.confirmAttendance(requiredMember(
                        membersById, requiredIntValue(memberIdNode, "attendee id")));
            }

            for (JsonNode taskNode : requiredArray(eventNode, "tasks")) {
                requireObject(taskNode, "task");
                Task task = new Task(
                        requiredText(taskNode, "description"),
                        requiredMember(membersById, requiredIntField(taskNode, "assignedMemberId")),
                        requiredDateTime(taskNode, "deadline"));
                if (requiredBoolean(taskNode, "completed")) {
                    task.markComplete();
                }
                event.addTask(task);
            }
            events.add(event);
        }

        return Snapshot.create(members, events);
    }

    private JsonNode toJson(EventReporter reporter) {
        List<Event> events = reporter.getEvents();
        List<EBoardMember> members = collectMembers(reporter, events);
        Map<EBoardMember, Integer> memberIds = new IdentityHashMap<>();
        for (int index = 0; index < members.size(); index++) {
            memberIds.put(members.get(index), index);
        }

        ObjectNode root = JSON.createObjectNode();
        root.put("version", FORMAT_VERSION);
        ArrayNode memberNodes = root.putArray("members");
        for (int index = 0; index < members.size(); index++) {
            EBoardMember member = members.get(index);
            ObjectNode memberNode = memberNodes.addObject();
            memberNode.put("id", index);
            memberNode.put("name", member.getName());
            memberNode.put("position", member.getPosition());
            memberNode.put("email", member.getEmail());
        }

        ArrayNode eventNodes = root.putArray("events");
        for (Event event : events) {
            ObjectNode eventNode = eventNodes.addObject();
            eventNode.put("name", event.getName());
            eventNode.put("dateTime", event.getDateTime().toString());
            eventNode.put("location", event.getLocation());

            ArrayNode attendees = eventNode.putArray("attendingMemberIds");
            for (EBoardMember member : event.getAttendingMembers()) {
                attendees.add(memberIds.get(member));
            }

            ArrayNode taskNodes = eventNode.putArray("tasks");
            for (Task task : event.getTasks()) {
                ObjectNode taskNode = taskNodes.addObject();
                taskNode.put("description", task.getDescription());
                taskNode.put("assignedMemberId", memberIds.get(task.getAssignedMember()));
                taskNode.put("deadline", task.getDeadline().toString());
                taskNode.put("completed", task.isCompleted());
            }
        }
        return root;
    }

    private List<EBoardMember> collectMembers(EventReporter reporter, List<Event> events) {
        List<EBoardMember> members = new ArrayList<>();
        Map<EBoardMember, Boolean> seen = new IdentityHashMap<>();
        for (EBoardMember member : reporter.getMembers()) {
            addMember(member, members, seen);
        }
        for (Event event : events) {
            for (EBoardMember member : event.getAttendingMembers()) {
                addMember(member, members, seen);
            }
            for (Task task : event.getTasks()) {
                addMember(task.getAssignedMember(), members, seen);
            }
        }
        return members;
    }

    private void addMember(EBoardMember member, List<EBoardMember> members,
            Map<EBoardMember, Boolean> seen) {
        if (!seen.containsKey(member)) {
            seen.put(member, Boolean.TRUE);
            members.add(member);
        }
    }

    private EBoardMember requiredMember(Map<Integer, EBoardMember> members, int id) throws IOException {
        EBoardMember member = members.get(id);
        if (member == null) {
            throw new IOException("Unknown E-Board member id: " + id);
        }
        return member;
    }

    private int requiredIntField(JsonNode object, String field) throws IOException {
        return requiredIntValue(object.get(field), field);
    }

    private int requiredIntValue(JsonNode value, String field) throws IOException {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new IOException("Expected integer field: " + field);
        }
        return value.intValue();
    }

    private String requiredText(JsonNode object, String field) throws IOException {
        JsonNode value = object.get(field);
        if (value == null || !value.isTextual()) {
            throw new IOException("Expected text field: " + field);
        }
        return value.textValue();
    }

    private LocalDateTime requiredDateTime(JsonNode object, String field) throws IOException {
        try {
            return LocalDateTime.parse(requiredText(object, field));
        } catch (DateTimeParseException exception) {
            throw new IOException("Invalid date/time field: " + field, exception);
        }
    }

    private boolean requiredBoolean(JsonNode object, String field) throws IOException {
        JsonNode value = object.get(field);
        if (value == null || !value.isBoolean()) {
            throw new IOException("Expected boolean field: " + field);
        }
        return value.booleanValue();
    }

    private ArrayNode requiredArray(JsonNode object, String field) throws IOException {
        JsonNode value = object.get(field);
        if (value == null || !value.isArray()) {
            throw new IOException("Expected array field: " + field);
        }
        return (ArrayNode) value;
    }

    private void requireObject(JsonNode value, String description) throws IOException {
        if (value == null || !value.isObject()) {
            throw new IOException("Expected a JSON object for " + description + ".");
        }
    }

    /**
     * Immutable snapshot of members and events reconstructed from a save file.
     */
    public static final class Snapshot {
        private final List<EBoardMember> members;
        private final List<Event> events;

        private Snapshot(List<EBoardMember> members, List<Event> events) {
            this.members = Collections.unmodifiableList(new ArrayList<>(members));
            this.events = Collections.unmodifiableList(new ArrayList<>(events));
        }

        private static Snapshot create(List<EBoardMember> members, List<Event> events) {
            return new Snapshot(members, events);
        }

        /**
         * Returns the snapshot's unmodifiable member list.
         *
         * @return the loaded members in file order
         */
        public List<EBoardMember> getMembers() {
            return members;
        }

        /**
         * Returns the snapshot's unmodifiable event list.
         *
         * @return the loaded events in file order
         */
        public List<Event> getEvents() {
            return events;
        }
    }
}
