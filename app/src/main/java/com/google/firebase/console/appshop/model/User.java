package com.google.firebase.console.appshop.model;

public class User {
    private String email;
    private String role;
    private String name;
    private String address;
    private String phone;

    // Required empty public constructor for Firebase
    public User() {
    }

    public User(String email, String role) {
        this.email = email;
        this.role = role;
        this.name = ""; // Default empty value
        this.address = ""; // Default empty value
        this.phone = ""; // Default empty value
    }

    public User(String email, String role, String name) {
        this.email = email;
        this.role = role;
        this.name = name;
        this.address = ""; // Default empty value
        this.phone = ""; // Default empty value
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
