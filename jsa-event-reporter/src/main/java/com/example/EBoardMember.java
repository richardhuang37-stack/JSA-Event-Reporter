package com.example;

import java.util.Objects;

public class EBoardMember {
    private String name;
    private String position;
    private String email;

    public EBoardMember(String name, String position, String email) {
        this.name = Objects.requireNonNull(name, "name");
        this.position = Objects.requireNonNull(position, "position");
        this.email = Objects.requireNonNull(email, "email");
    }

    /**
     * Updates this member's details without changing references to this member.
     *
     * @param name the member name
     * @param position the member's position
     * @param email the member's email address
     * @throws NullPointerException if any argument is {@code null}
     */
    public void updateDetails(String name, String position, String email) {
        String updatedName = Objects.requireNonNull(name, "name");
        String updatedPosition = Objects.requireNonNull(position, "position");
        String updatedEmail = Objects.requireNonNull(email, "email");
        this.name = updatedName;
        this.position = updatedPosition;
        this.email = updatedEmail;
    }

    public String getName() {
        return name;
    }

    public String getPosition() {
        return position;
    }

    public String getEmail() {
        return email;
    }
}
