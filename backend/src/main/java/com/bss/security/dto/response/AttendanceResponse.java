package com.bss.security.dto.response;

import com.bss.security.entity.Attendance;
import com.bss.security.entity.AttendanceStatus;
import com.bss.security.entity.SecurityGuard;
import com.bss.security.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class AttendanceResponse {

    private Long id;
    private Long guardId;
    private String employeeId;
    private String guardName;
    private String guardPhone;
    private String deploymentSite;
    private boolean guardActive;
    private Long supervisorId;
    private String supervisorName;
    private LocalDate attendanceDate;
    private AttendanceStatus status;
    private int overtimeCount;
    private String remarks;
    private boolean locked;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public AttendanceResponse() {
    }

    public static AttendanceResponse fromEntity(Attendance attendance, LocalDate istToday) {
        if (attendance == null) {
            return null;
        }
        SecurityGuard guard = attendance.getGuard();
        User supervisor = attendance.getSupervisor();

        AttendanceResponse dto = new AttendanceResponse();
        dto.setId(attendance.getId());
        if (guard != null) {
            dto.setGuardId(guard.getId());
            dto.setEmployeeId(guard.getEmployeeId());
            dto.setGuardName(guard.getFullName());
            dto.setGuardPhone(guard.getPhone());
            dto.setDeploymentSite(guard.getDeploymentSite());
            dto.setGuardActive(guard.isActive());
        }
        if (supervisor != null) {
            dto.setSupervisorId(supervisor.getId());
            dto.setSupervisorName(supervisor.getFullName());
        }
        dto.setAttendanceDate(attendance.getAttendanceDate());
        dto.setStatus(attendance.getStatus());
        dto.setOvertimeCount(attendance.getOvertimeCount());
        dto.setRemarks(attendance.getRemarks());
        dto.setLocked(!attendance.getAttendanceDate().equals(istToday));
        dto.setCreatedAt(attendance.getCreatedAt());
        dto.setUpdatedAt(attendance.getUpdatedAt());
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

    public String getGuardPhone() {
        return guardPhone;
    }

    public void setGuardPhone(String guardPhone) {
        this.guardPhone = guardPhone;
    }

    public String getDeploymentSite() {
        return deploymentSite;
    }

    public void setDeploymentSite(String deploymentSite) {
        this.deploymentSite = deploymentSite;
    }

    public boolean isGuardActive() {
        return guardActive;
    }

    public void setGuardActive(boolean guardActive) {
        this.guardActive = guardActive;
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

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public int getOvertimeCount() {
        return overtimeCount;
    }

    public void setOvertimeCount(int overtimeCount) {
        this.overtimeCount = overtimeCount;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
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
