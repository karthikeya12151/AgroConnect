
package com.agroconnect.dto;

import java.time.LocalDateTime;

import com.agroconnect.entity.Role;

public class UserResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final Role role;
    private final boolean enabled;
    private final LocalDateTime createdAt;

    public UserResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            Role role,
            boolean enabled,
            LocalDateTime createdAt) {

        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.enabled = enabled;
        this.createdAt = createdAt;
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

    public String getPhone() {
        return phone;
    }

    public Role getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
