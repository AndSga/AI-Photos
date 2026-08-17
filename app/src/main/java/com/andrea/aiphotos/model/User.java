package com.andrea.aiphotos.model;

public class User {
    private final String email;
    private final String pass;

    public User(String email, String pass) {
        this.email = email;
        this.pass = pass;
    }
    public String getEmail() {
        return email;
    }

    public String getPass() {
        return pass;
    }
}
