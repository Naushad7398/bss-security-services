package com.bss.security.dto.response;

import java.time.LocalDate;
import java.util.List;

public class MonthlyAttendanceReportResponse {

    private int year;
    private int month;
    private String monthName;
    private LocalDate istToday;
    private MonthlyAttendanceSummaryResponse summary;
    private List<GuardMonthlySummaryResponse> guardSummaries;
    private List<AttendanceResponse> records;

    public MonthlyAttendanceReportResponse() {
    }

    public MonthlyAttendanceReportResponse(int year, int month, String monthName, LocalDate istToday,
                                           MonthlyAttendanceSummaryResponse summary,
                                           List<GuardMonthlySummaryResponse> guardSummaries,
                                           List<AttendanceResponse> records) {
        this.year = year;
        this.month = month;
        this.monthName = monthName;
        this.istToday = istToday;
        this.summary = summary;
        this.guardSummaries = guardSummaries;
        this.records = records;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public String getMonthName() {
        return monthName;
    }

    public void setMonthName(String monthName) {
        this.monthName = monthName;
    }

    public LocalDate getIstToday() {
        return istToday;
    }

    public void setIstToday(LocalDate istToday) {
        this.istToday = istToday;
    }

    public MonthlyAttendanceSummaryResponse getSummary() {
        return summary;
    }

    public void setSummary(MonthlyAttendanceSummaryResponse summary) {
        this.summary = summary;
    }

    public List<GuardMonthlySummaryResponse> getGuardSummaries() {
        return guardSummaries;
    }

    public void setGuardSummaries(List<GuardMonthlySummaryResponse> guardSummaries) {
        this.guardSummaries = guardSummaries;
    }

    public List<AttendanceResponse> getRecords() {
        return records;
    }

    public void setRecords(List<AttendanceResponse> records) {
        this.records = records;
    }
}
