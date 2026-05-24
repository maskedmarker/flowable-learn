package org.example.learn.flowable.hello.web;

public class DemoUser {

    private final String username;
    private final String password;
    private final String displayName;

    public DemoUser(String username, String password, String displayName) {
        this.username = username;
        this.password = password;
        this.displayName = displayName;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getDisplayName() {
        return displayName;
    }
}
