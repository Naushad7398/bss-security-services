package com.bss.security.dto.response;

public class GuardMonthlySummaryResponse {

    private Long guardId;
    private String employeeId;
    private String fullName;
    private String phone;
    private String deploymentSite;
    private Long supervisorId;
    private String supervisorName;
    private boolean active;
    private long presentDays;
    private long absentDays;
    private long leaveDays;
    private long halfDays;
    private long totalOvertimeDays;
    private long totalMarkedDays;
    private double attendancePercentage;

    public GuardMonthlySummaryResponse() {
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getPresentDays() {
        return presentDays;
    }

    public void setPresentDays(long presentDays) {
        this.presentDays = presentDays;
    }

    public long getAbsentDays() {
        return absentDays;
    }

    public void setAbsentDays(long absentDays) {
        this.absentDays = absentDays;
    }

    public long getLeaveDays() {
        return leaveDays;
    }

    public void setLeaveDays(long leaveDays) {
        this.leaveDays = leaveDays;
    }

    public long getHalfDays() {
        return halfDays;
    }

    public void setHalfDays(long halfDays) {
        this.halfDays = halfDays;
    }

    public long getTotalOvertimeDays() {
        return totalOvertimeDays;
    }

    public void setTotalOvertimeDays(long totalOvertimeDays) {
        this.totalOvertimeDays = totalOvertimeDays;
    }

    public long getTotalMarkedDays() {
        return totalMarkedDays;
    }

    public void setTotalMarkedDays(long totalMarkedDays) {
        this.totalMarkedDays = totalMarkedDays;
    }

    public double getAttendancePercentage() {
        return attendancePercentage;
    }

    public void setAttendancePercentage(double attendancePercentage) {
        this.attendancePercentage = attendancePercentage;
    }
}
