package com.bss.security.dto.response;

import java.time.LocalDate;
import java.util.List;

public class DailyAttendanceReportResponse {

    private LocalDate date;
    private LocalDate istToday;
    private boolean locked;
    private DailyAttendanceSummaryResponse summary;
    private List<GuardDailyAttendanceItemResponse> records;

    public DailyAttendanceReportResponse() {
    }

    public DailyAttendanceReportResponse(LocalDate date, LocalDate istToday, boolean locked,
                                         DailyAttendanceSummaryResponse summary,
                                         List<GuardDailyAttendanceItemResponse> records) {
        this.date = date;
        this.istToday = istToday;
        this.locked = locked;
        this.summary = summary;
        this.records = records;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalDate getIstToday() {
        return istToday;
    }

    public void setIstToday(LocalDate istToday) {
        this.istToday = istToday;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public DailyAttendanceSummaryResponse getSummary() {
        return summary;
    }

    public void setSummary(DailyAttendanceSummaryResponse summary) {
        this.summary = summary;
    }

    public List<GuardDailyAttendanceItemResponse> getRecords() {
        return records;
    }

    public void setRecords(List<GuardDailyAttendanceItemResponse> records) {
        this.records = records;
    }
}
