package com.campusclaim.model;

/** Simple in-memory staff account used by the demonstration login screen. */
public class User {
    private String username;
    private String password;
    private String staffName;

    public User(String username, String password, String staffName) {
        this.username = username;
        this.password = password;
        this.staffName = staffName;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getStaffName() { return staffName; }

    public boolean validateLogin(String inputUser, String inputPass) {
        return username.equals(inputUser) && password.equals(inputPass);
    }
}