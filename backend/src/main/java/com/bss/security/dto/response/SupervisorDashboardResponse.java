package com.bss.security.dto.response;

import java.time.LocalDate;
import java.util.List;

public class SupervisorDashboardResponse {

    private LocalDate istDate;
    private long totalAssignedGuards;
    private long inactiveAssignedGuards;
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private long halfDayCount;
    private long pendingCount;
    private long markedCount;
    private long todayOvertimeCount;
    private List<GuardDailyAttendanceItemResponse> todayRoster;

    public SupervisorDashboardResponse() {
    }

    public LocalDate getIstDate() {
        return istDate;
    }

    public void setIstDate(LocalDate istDate) {
        this.istDate = istDate;
    }

    public long getTotalAssignedGuards() {
        return totalAssignedGuards;
    }

    public void setTotalAssignedGuards(long totalAssignedGuards) {
        this.totalAssignedGuards = totalAssignedGuards;
    }

    public long getInactiveAssignedGuards() {
        return inactiveAssignedGuards;
    }

    public void setInactiveAssignedGuards(long inactiveAssignedGuards) {
        this.inactiveAssignedGuards = inactiveAssignedGuards;
    }

    public long getPresentCount() {
        return presentCount;
    }

    public void setPresentCount(long presentCount) {
        this.presentCount = presentCount;
    }

    public long getAbsentCount() {
        return absentCount;
    }

    public void setAbsentCount(long absentCount) {
        this.absentCount = absentCount;
    }

    public long getLeaveCount() {
        return leaveCount;
    }

    public void setLeaveCount(long leaveCount) {
        this.leaveCount = leaveCount;
    }

    public long getHalfDayCount() {
        return halfDayCount;
    }

    public void setHalfDayCount(long halfDayCount) {
        this.halfDayCount = halfDayCount;
    }

    public long getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(long pendingCount) {
        this.pendingCount = pendingCount;
    }

    public long getMarkedCount() {
        return markedCount;
    }

    public void setMarkedCount(long markedCount) {
        this.markedCount = markedCount;
    }

    public long getTodayOvertimeCount() {
        return todayOvertimeCount;
    }

    public void setTodayOvertimeCount(long todayOvertimeCount) {
        this.todayOvertimeCount = todayOvertimeCount;
    }

    public List<GuardDailyAttendanceItemResponse> getTodayRoster() {
        return todayRoster;
    }

    public void setTodayRoster(List<GuardDailyAttendanceItemResponse> todayRoster) {
        this.todayRoster = todayRoster;
    }
}
