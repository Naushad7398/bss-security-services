package com.bss.security.dto.response;

import java.time.LocalDate;

public class PayrollDailyBreakdownItem {

    private LocalDate date;
    private String dayOfWeek;
    private String status;
    private int overtimeCount;
    private String remarks;
    private String supervisorName;
    private boolean locked;

    public PayrollDailyBreakdownItem() {
    }

    public PayrollDailyBreakdownItem(LocalDate date, String dayOfWeek, String status,
                                     int overtimeCount, String remarks, String supervisorName, boolean locked) {
        this.date = date;
        this.dayOfWeek = dayOfWeek;
        this.status = status;
        this.overtimeCount = overtimeCount;
        this.remarks = remarks;
        this.supervisorName = supervisorName;
        this.locked = locked;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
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

    public String getSupervisorName() {
        return supervisorName;
    }

    public void setSupervisorName(String supervisorName) {
        this.supervisorName = supervisorName;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }
}
