package com.bss.security.dto.response;

import com.bss.security.entity.SecurityGuard;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class SecurityGuardResponse {

    private Long id;
    private String employeeId;
    private String fullName;
    private String phone;
    private String deploymentSite;
    private String designation;
    private String address;
    private String height;
    private boolean hasPhoto;
    private String photoUrl;
    private Long sourceApplicationId;
    private LocalDate joiningDate;
    private boolean active;
    private Long supervisorId;
    private String supervisorName;
    private String supervisorEmail;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SecurityGuardResponse() {
    }

    public static SecurityGuardResponse fromEntity(SecurityGuard guard) {
        return fromEntity(guard, true);
    }

    /**
     * Builds a guard DTO; supervisor views omit sensitive onboarding/application metadata.
     */
    public static SecurityGuardResponse fromEntity(SecurityGuard guard, boolean includeOnboardingDetails) {
        if (guard == null) {
            return null;
        }
        SecurityGuardResponse dto = new SecurityGuardResponse();
        dto.setId(guard.getId());
        dto.setEmployeeId(guard.getEmployeeId());
        dto.setFullName(guard.getFullName());
        dto.setPhone(guard.getPhone());
        dto.setDeploymentSite(guard.getDeploymentSite());
        dto.setDesignation(guard.getDesignation());
        dto.setJoiningDate(guard.getJoiningDate());
        dto.setActive(guard.isActive());
        dto.setSupervisorId(guard.getSupervisor() != null ? guard.getSupervisor().getId() : null);
        dto.setSupervisorName(guard.getSupervisor() != null ? guard.getSupervisor().getFullName() : null);
        dto.setSupervisorEmail(guard.getSupervisor() != null ? guard.getSupervisor().getEmail() : null);
        dto.setCreatedAt(guard.getCreatedAt());
        dto.setUpdatedAt(guard.getUpdatedAt());

        if (includeOnboardingDetails) {
            dto.setAddress(guard.getAddress());
            dto.setHeight(guard.getHeight());
            boolean hasPhoto = guard.getPhotoPath() != null && !guard.getPhotoPath().trim().isEmpty();
            dto.setHasPhoto(hasPhoto);
            dto.setPhotoUrl(hasPhoto ? "/api/admin/guards/" + guard.getId() + "/photo" : null);
            dto.setSourceApplicationId(guard.getSourceApplication() != null ? guard.getSourceApplication().getId() : null);
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDeploymentSite() {
        return deploymentSite;
    }

    public void setDeploymentSite(String deploymentSite) {
        this.deploymentSite = deploymentSite;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getHeight() {
        return height;
    }

    public void setHeight(String height) {
        this.height = height;
    }

    public boolean isHasPhoto() {
        return hasPhoto;
    }

    public void setHasPhoto(boolean hasPhoto) {
        this.hasPhoto = hasPhoto;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public Long getSourceApplicationId() {
        return sourceApplicationId;
    }

    public void setSourceApplicationId(Long sourceApplicationId) {
        this.sourceApplicationId = sourceApplicationId;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Long getSupervisorId() {
        return supervisorId;
    }

    public void setSupervisorId(Long supervisorId) {
        this.supervisorId = supervisorId;
    }

    public String getSupervisorName() {
        return supervisorName;
    }

    public void setSupervisorName(String supervisorName) {
        this.supervisorName = supervisorName;
    }

    public String getSupervisorEmail() {
        return supervisorEmail;
    }

    public void setSupervisorEmail(String supervisorEmail) {
        this.supervisorEmail = supervisorEmail;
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
