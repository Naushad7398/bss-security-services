package com.bss.security.dto.response;

public class DailyAttendanceSummaryResponse {

    private long totalGuards;
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private long halfDayCount;
    private long pendingCount;
    private long markedCount;
    private long totalOvertimeCount;

    public DailyAttendanceSummaryResponse() {
    }

    public DailyAttendanceSummaryResponse(long totalGuards, long presentCount, long absentCount,
                                          long leaveCount, long halfDayCount, long pendingCount, long markedCount) {
        this(totalGuards, presentCount, absentCount, leaveCount, halfDayCount, pendingCount, markedCount, 0L);
    }

    public DailyAttendanceSummaryResponse(long totalGuards, long presentCount, long absentCount,
                                          long leaveCount, long halfDayCount, long pendingCount,
                                          long markedCount, long totalOvertimeCount) {
        this.totalGuards = totalGuards;
        this.presentCount = presentCount;
        this.absentCount = absentCount;
        this.leaveCount = leaveCount;
        this.halfDayCount = halfDayCount;
        this.pendingCount = pendingCount;
        this.markedCount = markedCount;
        this.totalOvertimeCount = totalOvertimeCount;
    }

    public long getTotalGuards() {
        return totalGuards;
    }

    public void setTotalGuards(long totalGuards) {
        this.totalGuards = totalGuards;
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

    public long getTotalOvertimeCount() {
        return totalOvertimeCount;
    }

    public void setTotalOvertimeCount(long totalOvertimeCount) {
        this.totalOvertimeCount = totalOvertimeCount;
    }
}
