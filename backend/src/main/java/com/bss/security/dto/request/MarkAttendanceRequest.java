package com.bss.security.dto.request;

import com.bss.security.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MarkAttendanceRequest {

    @NotNull(message = "Security guard ID is required")
    private Long guardId;

    private LocalDate attendanceDate;

    @NotNull(message = "Attendance status is required")
    private AttendanceStatus status;

    private BigDecimal overtimeCount;

    private Boolean overtime;

    @Size(max = 500, message = "Remarks must not exceed 500 characters")
    private String remarks;

    public MarkAttendanceRequest() {
    }

    public Long getGuardId() {
        return guardId;
    }

    public void setGuardId(Long guardId) {
        this.guardId = guardId;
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

    public BigDecimal getOvertimeCount() {
        return overtimeCount;
    }

    public void setOvertimeCount(BigDecimal overtimeCount) {
        this.overtimeCount = overtimeCount;
    }

    public Boolean getOvertime() {
        return overtime;
    }

    public void setOvertime(Boolean overtime) {
        this.overtime = overtime;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
