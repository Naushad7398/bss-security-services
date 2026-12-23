package com.bss.security.dto.response;

import com.bss.security.entity.EmployeeSalary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class EmployeeSalaryResponse {

    private static final BigDecimal THIRTY = BigDecimal.valueOf(30);

    private Long id;
    private Long guardId;
    private String employeeId;
    private String guardName;
    private String deploymentSite;
    private String designation;
    private boolean guardActive;
    private BigDecimal monthlySalary;
    private BigDecimal perDaySalary;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private boolean current;
    private String notes;
    private String createdByAdminName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static EmployeeSalaryResponse fromEntity(EmployeeSalary salary) {
        EmployeeSalaryResponse dto = new EmployeeSalaryResponse();
        dto.setId(salary.getId());
        if (salary.getGuard() != null) {
            dto.setGuardId(salary.getGuard().getId());
            dto.setEmployeeId(salary.getGuard().getEmployeeId());
            dto.setGuardName(salary.getGuard().getFullName());
            dto.setDeploymentSite(salary.getGuard().getDeploymentSite());
            dto.setDesignation(salary.getGuard().getDesignation());
            dto.setGuardActive(salary.getGuard().isActive());
        }
        dto.setMonthlySalary(salary.getMonthlySalary());
        dto.setPerDaySalary(salary.getMonthlySalary() != null
                ? salary.getMonthlySalary().divide(THIRTY, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        dto.setEffectiveFrom(salary.getEffectiveFrom());
        dto.setEffectiveTo(salary.getEffectiveTo());
        dto.setCurrent(salary.getEffectiveTo() == null);
        dto.setNotes(salary.getNotes());
        dto.setCreatedByAdminName(salary.getCreatedByAdmin() != null ? salary.getCreatedByAdmin().getFullName() : null);
        dto.setCreatedAt(salary.getCreatedAt());
        dto.setUpdatedAt(salary.getUpdatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGuardId() {
        return guardId;
    }

    public void setGuardId(Long guardId) {
        this.guardId = guardId;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public String getGuardName() {
        return guardName;
    }

    public void setGuardName(String guardName) {
        this.guardName = guardName;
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

    public boolean isGuardActive() {
        return guardActive;
    }

    public void setGuardActive(boolean guardActive) {
        this.guardActive = guardActive;
    }

    public BigDecimal getMonthlySalary() {
        return monthlySalary;
    }

    public void setMonthlySalary(BigDecimal monthlySalary) {
        this.monthlySalary = monthlySalary;
    }

    public BigDecimal getPerDaySalary() {
        return perDaySalary;
    }

    public void setPerDaySalary(BigDecimal perDaySalary) {
        this.perDaySalary = perDaySalary;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDate getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(LocalDate effectiveTo) {
        this.effectiveTo = effectiveTo;
    }

    public boolean isCurrent() {
        return current;
    }

    public void setCurrent(boolean current) {
        this.current = current;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCreatedByAdminName() {
        return createdByAdminName;
    }

    public void setCreatedByAdminName(String createdByAdminName) {
        this.createdByAdminName = createdByAdminName;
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
