package com.bss.security.dto.response;

import java.util.List;

public class PayrollGenerationResultResponse {

    private int year;
    private int month;
    private int createdCount;
    private int recalculatedCount;
    private int skippedLockedCount;
    private int skippedNotJoinedCount;
    private int guardsWithoutSalaryCount;
    private List<String> guardsWithoutSalary;
    private String message;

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

    public int getCreatedCount() {
        return createdCount;
    }

    public void setCreatedCount(int createdCount) {
        this.createdCount = createdCount;
    }

    public int getRecalculatedCount() {
        return recalculatedCount;
    }

    public void setRecalculatedCount(int recalculatedCount) {
        this.recalculatedCount = recalculatedCount;
    }

    public int getSkippedLockedCount() {
        return skippedLockedCount;
    }

    public void setSkippedLockedCount(int skippedLockedCount) {
        this.skippedLockedCount = skippedLockedCount;
    }

    public int getSkippedNotJoinedCount() {
        return skippedNotJoinedCount;
    }

    public void setSkippedNotJoinedCount(int skippedNotJoinedCount) {
        this.skippedNotJoinedCount = skippedNotJoinedCount;
    }

    public int getGuardsWithoutSalaryCount() {
        return guardsWithoutSalaryCount;
    }

    public void setGuardsWithoutSalaryCount(int guardsWithoutSalaryCount) {
        this.guardsWithoutSalaryCount = guardsWithoutSalaryCount;
    }

    public List<String> getGuardsWithoutSalary() {
        return guardsWithoutSalary;
    }

    public void setGuardsWithoutSalary(List<String> guardsWithoutSalary) {
        this.guardsWithoutSalary = guardsWithoutSalary;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
