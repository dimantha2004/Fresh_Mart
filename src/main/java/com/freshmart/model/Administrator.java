package com.freshmart.model;

import com.freshmart.util.Validator;

public class Administrator extends User {
    private static final long serialVersionUID = 1L;

    private final String username;

    public Administrator(String username, String fullName, String plainPassword) {
        super(fullName, plainPassword);
        this.username = Validator.requireText(username, "Username").toLowerCase();
    }

    private Administrator(String username, String fullName, String storedHash, boolean restoring) {
        super(fullName, storedHash, restoring);
        this.username = username;
    }

    public static Administrator restore(String username, String fullName, String storedHash) {
        return new Administrator(username, fullName, storedHash, true);
    }

    @Override
    public String getId() { return username; }

    @Override
    public String getLoginId() { return username; }

    @Override
    public Role getRole() { return Role.ADMINISTRATOR; }
}
