package com.example;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class EventReporterStoreTest {
    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void usesDefaultDataLocationAndRejectsNullPath() {
        Path expectedDataFile = Path.of(System.getProperty("user.dir"),
                ".jsa-event-reporter", "data.json");

        assertEquals(expectedDataFile, EventReporterStore.defaultDataFile());
        assertThrows(NullPointerException.class, () -> new EventReporterStore(null));
    }

    @Test
    public void roundTripsAnEmptyReporter() throws Exception {
        Path dataFile = temporaryFolder.getRoot().toPath().resolve("empty-data.json");
        EventReporterStore store = new EventReporterStore(dataFile);

        store.save(new EventReporter());

        EventReporterStore.Snapshot snapshot = store.load().get();
        assertTrue(snapshot.getMembers().isEmpty());
        assertTrue(snapshot.getEvents().isEmpty());
    }

    @Test
    public void roundTripsEventsMembersAttendanceTasksAndCompletion() throws Exception {
        Path dataFile = temporaryFolder.getRoot().toPath()
                .resolve(".jsa-event-reporter").resolve("data.json");
        EventReporter reporter = new EventReporter();
        EBoardMember president = new EBoardMember("Alex Johnson", "President", "alex@example.com");
        EBoardMember secretary = new EBoardMember("Morgan Lee", "Secretary", "morgan@example.com");
        reporter.addMember(president);
        reporter.addMember(secretary);

        LocalDateTime eventDateTime = LocalDateTime.of(2026, 12, 20, 18, 30);
        Event event = new Event("Winter Social", eventDateTime, "Student Union");
        Task completedTask = new Task("Reserve venue", president, eventDateTime.minusDays(2));
        completedTask.markComplete();
        Task openTask = new Task("Prepare agenda", secretary, eventDateTime.minusDays(1));
        event.addTask(completedTask);
        event.addTask(openTask);
        event.confirmAttendance(secretary);
        reporter.addEvent(event);

        EventReporterStore store = new EventReporterStore(dataFile);
        assertFalse(store.load().isPresent());
        store.save(reporter);
        store.save(reporter);

        Optional<EventReporterStore.Snapshot> loaded = new EventReporterStore(dataFile).load();
        assertTrue(loaded.isPresent());
        EventReporterStore.Snapshot snapshot = loaded.get();
        assertEquals(2, snapshot.getMembers().size());
        assertEquals(1, snapshot.getEvents().size());

        EBoardMember loadedPresident = snapshot.getMembers().get(0);
        EBoardMember loadedSecretary = snapshot.getMembers().get(1);
        Event loadedEvent = snapshot.getEvents().get(0);
        assertEquals("Winter Social", loadedEvent.getName());
        assertEquals(eventDateTime, loadedEvent.getDateTime());
        assertEquals("Student Union", loadedEvent.getLocation());
        assertSame(loadedSecretary, loadedEvent.getAttendingMembers().get(0));
        assertEquals(2, loadedEvent.getTasks().size());
        assertSame(loadedPresident, loadedEvent.getTasks().get(0).getAssignedMember());
        assertTrue(loadedEvent.getTasks().get(0).isCompleted());
        assertSame(loadedSecretary, loadedEvent.getTasks().get(1).getAssignedMember());
        assertFalse(loadedEvent.getTasks().get(1).isCompleted());
    }

    @Test
    public void refusesToOverwriteMalformedExistingData() throws Exception {
        Path dataFile = temporaryFolder.getRoot().toPath().resolve("data.json");
        byte[] malformedData = "{ not valid json".getBytes(StandardCharsets.UTF_8);
        Files.write(dataFile, malformedData);
        EventReporterStore store = new EventReporterStore(dataFile);

        assertThrows(IOException.class, store::load);
        assertThrows(IOException.class, () -> store.save(new EventReporter()));

        assertArrayEquals(malformedData, Files.readAllBytes(dataFile));
    }

    @Test
    public void rejectsUnknownMemberReferences() throws Exception {
        Path dataFile = temporaryFolder.getRoot().toPath().resolve("data.json");
        String invalidData = "{\"version\":1,\"members\":[],\"events\":[{"
                + "\"name\":\"Winter Social\",\"dateTime\":\"2026-12-20T18:30\","
                + "\"location\":\"Student Union\",\"attendingMemberIds\":[7],\"tasks\":[]}]}";
        Files.write(dataFile, invalidData.getBytes(StandardCharsets.UTF_8));

        IOException exception = assertThrows(IOException.class,
                () -> new EventReporterStore(dataFile).load());

        assertTrue(exception.getMessage().contains("left unchanged"));
        assertTrue(Files.exists(dataFile));
    }

    @Test
    public void rejectsInvalidRootsVersionsAndIntegerFields() throws Exception {
        assertInvalidData("", "JSON object");
        assertInvalidData("[]", "JSON object");
        assertInvalidData("{\"version\":2,\"members\":[],\"events\":[]}",
                "Unsupported save file version: 2");
        assertInvalidData("{\"members\":[],\"events\":[]}", "Expected integer field: version");
        assertInvalidData("{\"version\":\"1\",\"members\":[],\"events\":[]}",
                "Expected integer field: version");
        assertInvalidData("{\"version\":2147483648,\"members\":[],\"events\":[]}",
                "Expected integer field: version");
    }

    @Test
    public void rejectsDuplicateMemberIdsAndNonObjectRecords() throws Exception {
        String member = "{\"id\":0,\"name\":\"Alex\",\"position\":\"President\","
                + "\"email\":\"alex@example.com\"}";
        assertInvalidData(root("[" + member + "," + member + "]", "[]"),
                "Duplicate member id: 0");
        assertInvalidData(root("[1]", "[]"), "JSON object for member");
        assertInvalidData(root("[]", "[1]"), "JSON object for event");
    }

    @Test
    public void rejectsMissingOrWrongTextFieldsAndInvalidDateTimes() throws Exception {
        assertInvalidData(root("[{\"id\":0,\"position\":\"President\","
                + "\"email\":\"alex@example.com\"}]", "[]"), "Expected text field: name");
        assertInvalidData(root("[{\"id\":0,\"name\":7,\"position\":\"President\","
                + "\"email\":\"alex@example.com\"}]", "[]"), "Expected text field: name");
        assertInvalidData(root("[]", "[{\"name\":\"Social\",\"dateTime\":\"tomorrow\","
                + "\"location\":\"Student Union\",\"attendingMemberIds\":[],\"tasks\":[]}]"),
                "Invalid date/time field: dateTime");
    }

    @Test
    public void rejectsInvalidArraysAndTaskCompletionFields() throws Exception {
        String member = "{\"id\":0,\"name\":\"Alex\",\"position\":\"President\","
                + "\"email\":\"alex@example.com\"}";
        assertInvalidData("{\"version\":1,\"members\":{},\"events\":[]}",
                "Expected array field: members");
        assertInvalidData(root("[]", "[{\"name\":\"Social\","
                + "\"dateTime\":\"2026-12-20T18:30\",\"location\":\"Student Union\","
                + "\"attendingMemberIds\":\"none\",\"tasks\":[]}]"),
                "Expected array field: attendingMemberIds");
        assertInvalidData(root("[" + member + "]", "[{\"name\":\"Social\","
                + "\"dateTime\":\"2026-12-20T18:30\",\"location\":\"Student Union\","
                + "\"attendingMemberIds\":[],\"tasks\":[{\"description\":\"Plan\","
                + "\"assignedMemberId\":0,\"deadline\":\"2026-12-19T18:30\","
                + "\"completed\":\"false\"}]}]"), "Expected boolean field: completed");
        assertInvalidData(root("[]", "[{\"name\":\"Social\","
                + "\"dateTime\":\"2026-12-20T18:30\",\"location\":\"Student Union\","
                + "\"attendingMemberIds\":[]}]"), "Expected array field: tasks");
    }

    @Test
    public void rejectsTasksAssignedToUnknownMembers() throws Exception {
        String member = "{\"id\":0,\"name\":\"Alex\",\"position\":\"President\","
                + "\"email\":\"alex@example.com\"}";
        String event = "{\"name\":\"Social\",\"dateTime\":\"2026-12-20T18:30\","
                + "\"location\":\"Student Union\",\"attendingMemberIds\":[],"
                + "\"tasks\":[{\"description\":\"Plan\",\"assignedMemberId\":7,"
                + "\"deadline\":\"2026-12-19T18:30\",\"completed\":false}]}";

        assertInvalidData(root("[" + member + "]", "[" + event + "]"),
                "Unknown E-Board member id: 7");
    }

    private void assertInvalidData(String json, String expectedCauseMessage) throws IOException {
        Path dataFile = temporaryFolder.newFile().toPath();
        Files.write(dataFile, json.getBytes(StandardCharsets.UTF_8));

        IOException exception = assertThrows(IOException.class,
                () -> new EventReporterStore(dataFile).load());

        assertTrue(exception.getMessage().contains("left unchanged"));
        assertTrue(exception.getCause().getMessage().contains(expectedCauseMessage));
    }

    private String root(String members, String events) {
        return "{\"version\":1,\"members\":" + members + ",\"events\":" + events + "}";
    }
}
