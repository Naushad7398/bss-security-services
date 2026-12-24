package com.bss.security.dto.response;

public class MonthlyAttendanceSummaryResponse {

    private long totalGuards;
    private long totalRecords;
    private long presentCount;
    private long absentCount;
    private long leaveCount;
    private long halfDayCount;
    private long totalOvertimeCount;
    private double attendanceRatePercentage;

    public MonthlyAttendanceSummaryResponse() {
    }

    public MonthlyAttendanceSummaryResponse(long totalGuards, long totalRecords, long presentCount,
                                            long absentCount, long leaveCount, long halfDayCount,
                                            double attendanceRatePercentage) {
        this(totalGuards, totalRecords, presentCount, absentCount, leaveCount, halfDayCount, 0L, attendanceRatePercentage);
    }

    public MonthlyAttendanceSummaryResponse(long totalGuards, long totalRecords, long presentCount,
                                            long absentCount, long leaveCount, long halfDayCount,
                                            long totalOvertimeCount, double attendanceRatePercentage) {
        this.totalGuards = totalGuards;
        this.totalRecords = totalRecords;
        this.presentCount = presentCount;
        this.absentCount = absentCount;
        this.leaveCount = leaveCount;
        this.halfDayCount = halfDayCount;
        this.totalOvertimeCount = totalOvertimeCount;
        this.attendanceRatePercentage = attendanceRatePercentage;
    }

    public long getTotalGuards() {
        return totalGuards;
    }

    public void setTotalGuards(long totalGuards) {
        this.totalGuards = totalGuards;
    }

    public long getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(long totalRecords) {
        this.totalRecords = totalRecords;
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

    public long getTotalOvertimeCount() {
        return totalOvertimeCount;
    }

    public void setTotalOvertimeCount(long totalOvertimeCount) {
        this.totalOvertimeCount = totalOvertimeCount;
    }

    public double getAttendanceRatePercentage() {
        return attendanceRatePercentage;
    }

    public void setAttendanceRatePercentage(double attendanceRatePercentage) {
        this.attendanceRatePercentage = attendanceRatePercentage;
    }
}
