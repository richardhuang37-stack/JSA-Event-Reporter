package com.example;

import java.util.Objects;

/**
 * An E-Board member whose details can be used for event attendance and task assignments.
 */
public class EBoardMember {
    private String name;
    private String position;
    private String email;

    /**
     * Creates an E-Board member.
     *
     * @param name the member's name
     * @param position the member's position
     * @param email the member's email address
     * @throws NullPointerException if any argument is {@code null}
     */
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

    /**
     * Returns the member's name.
     *
     * @return the current name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the member's E-Board position.
     *
     * @return the current position
     */
    public String getPosition() {
        return position;
    }

    /**
     * Returns the member's email address.
     *
     * @return the current email address
     */
    public String getEmail() {
        return email;
    }
}
