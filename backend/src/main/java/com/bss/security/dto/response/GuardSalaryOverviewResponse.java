package com.bss.security.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class GuardSalaryOverviewResponse {

    private Long guardId;
    private String employeeId;
    private String fullName;
    private String deploymentSite;
    private String designation;
    private Long supervisorId;
    private String supervisorName;
    private LocalDate joiningDate;
    private boolean active;

    private Long currentSalaryId;
    private BigDecimal currentMonthlySalary;
    private BigDecimal perDaySalary;
    private LocalDate effectiveFrom;
    private int historyCount;
    private List<EmployeeSalaryResponse> history;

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

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public Long getCurrentSalaryId() {
        return currentSalaryId;
    }

    public void setCurrentSalaryId(Long currentSalaryId) {
        this.currentSalaryId = currentSalaryId;
    }

    public BigDecimal getCurrentMonthlySalary() {
        return currentMonthlySalary;
    }

    public void setCurrentMonthlySalary(BigDecimal currentMonthlySalary) {
        this.currentMonthlySalary = currentMonthlySalary;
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

    public int getHistoryCount() {
        return historyCount;
    }

    public void setHistoryCount(int historyCount) {
        this.historyCount = historyCount;
    }

    public List<EmployeeSalaryResponse> getHistory() {
        return history;
    }

    public void setHistory(List<EmployeeSalaryResponse> history) {
        this.history = history;
    }
}
