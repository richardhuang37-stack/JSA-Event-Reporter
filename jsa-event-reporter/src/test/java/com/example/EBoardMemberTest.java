package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class EBoardMemberTest {
    @Test
    public void storesMemberDetails() {
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");

        assertEquals("Alex Johnson", member.getName());
        assertEquals("President", member.getPosition());
        assertEquals("alex@example.com", member.getEmail());
    }

    @Test
    public void updatesMemberDetails() {
        EBoardMember member = new EBoardMember("Alex Johnson", "President", "alex@example.com");

        member.updateDetails("Morgan Lee", "Secretary", "morgan@example.com");

        assertEquals("Morgan Lee", member.getName());
        assertEquals("Secretary", member.getPosition());
        assertEquals("morgan@example.com", member.getEmail());
    }

    @Test
    public void rejectsNullDetails() {
        assertThrows(NullPointerException.class,
                () -> new EBoardMember(null, "President", "alex@example.com"));
        assertThrows(NullPointerException.class,
                () -> new EBoardMember("Alex Johnson", null, "alex@example.com"));
        assertThrows(NullPointerException.class,
                () -> new EBoardMember("Alex Johnson", "President", null));
    }
}
