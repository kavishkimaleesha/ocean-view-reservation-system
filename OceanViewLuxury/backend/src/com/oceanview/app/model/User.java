package com.oceanview.app.model;

public class User {
    private final int id;
    private final String username;
    private final String email;
    private final String password;
    private final String role;

    /**
     * Constructor used by older code (no email).
     */
    public User(int id, String username, String password, String role) {
        this(id, username, null, password, role);
    }

    /**
     * Constructor used by newer code (with email).
     */
    public User(int id, String username, String email, String password, String role) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
}
