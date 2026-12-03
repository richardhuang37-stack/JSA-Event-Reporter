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
}
