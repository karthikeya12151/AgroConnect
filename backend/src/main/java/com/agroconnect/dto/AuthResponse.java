package com.agroconnect.dto;

import com.agroconnect.entity.Role;

public class AuthResponse {

    private final String token;
    private final Long id;
    private final String fullName;
    private final String email;
    private final Role role;

    public AuthResponse(String token, Long id, String fullName,
                        String email, Role role) {
        this.token = token;
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}
