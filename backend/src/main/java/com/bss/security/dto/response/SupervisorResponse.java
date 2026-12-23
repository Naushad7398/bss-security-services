package com.bss.security.dto.response;

import com.bss.security.entity.Role;
import com.bss.security.entity.User;

import java.time.LocalDateTime;

public class SupervisorResponse {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private Role role;
    private boolean enabled;
    private long assignedGuardCount;
    private long activeGuardCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SupervisorResponse() {
    }

    public SupervisorResponse(Long id, String fullName, String email, String phone, Role role,
                              boolean enabled, long assignedGuardCount, long activeGuardCount,
                              LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.enabled = enabled;
        this.assignedGuardCount = assignedGuardCount;
        this.activeGuardCount = activeGuardCount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static SupervisorResponse fromEntity(User user, long assignedGuardCount, long activeGuardCount) {
        if (user == null) {
            return null;
        }
        return new SupervisorResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isEnabled(),
                assignedGuardCount,
                activeGuardCount,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getAssignedGuardCount() {
        return assignedGuardCount;
    }

    public void setAssignedGuardCount(long assignedGuardCount) {
        this.assignedGuardCount = assignedGuardCount;
    }

    public long getActiveGuardCount() {
        return activeGuardCount;
    }

    public void setActiveGuardCount(long activeGuardCount) {
        this.activeGuardCount = activeGuardCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
