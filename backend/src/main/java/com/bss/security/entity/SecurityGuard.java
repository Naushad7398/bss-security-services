package com.bss.security.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "security_guards",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_security_guard_employee_id", columnNames = {"employee_id"})
    },
    indexes = {
        @Index(name = "idx_security_guard_supervisor", columnList = "supervisor_id"),
        @Index(name = "idx_security_guard_active", columnList = "active"),
        @Index(name = "idx_security_guard_site", columnList = "deployment_site")
    }
)
public class SecurityGuard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false, unique = true, length = 50)
    private String employeeId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "deployment_site", nullable = false, length = 200)
    private String deploymentSite;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supervisor_id")
    private User supervisor;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "designation", length = 150)
    private String designation;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "height", length = 32)
    private String height;

    @Column(name = "photo_path", length = 500)
    private String photoPath;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", unique = true)
    private Application sourceApplication;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public SecurityGuard() {
    }

    public SecurityGuard(String employeeId, String fullName, String phone, String deploymentSite,
                         User supervisor, LocalDate joiningDate, boolean active) {
        this.employeeId = employeeId;
        this.fullName = fullName;
        this.phone = phone;
        this.deploymentSite = deploymentSite;
        this.supervisor = supervisor;
        this.joiningDate = joiningDate;
        this.active = active;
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

    public User getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(User supervisor) {
        this.supervisor = supervisor;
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

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    public Application getSourceApplication() {
        return sourceApplication;
    }

    public void setSourceApplication(Application sourceApplication) {
        this.sourceApplication = sourceApplication;
    }
}
