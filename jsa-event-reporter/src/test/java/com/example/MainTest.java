package com.example;

import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class MainTest {
    @Test
    public void printsSampleEventSummary() throws Exception {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8.name()));
            Main.main(new String[0]);
        } finally {
            System.setOut(originalOut);
        }

        String summary = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(summary.contains("Event: JSA Welcome Social"));
        assertTrue(summary.contains("Attending members:"));
        assertTrue(summary.contains("Status: Complete"));
        assertTrue(summary.contains("Status: Incomplete"));
    }
}
