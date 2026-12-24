package com.bss.security.dto.response;

import java.math.BigDecimal;
import java.util.List;

public class PayrollDashboardSummaryResponse {

    private long totalEmployees;
    private BigDecimal totalWorkingDays = BigDecimal.ZERO;
    private long totalOvertime;
    private BigDecimal totalSalaryPayable = BigDecimal.ZERO;
    private BigDecimal totalSalaryPaid = BigDecimal.ZERO;
    private BigDecimal pendingSalaryAmount = BigDecimal.ZERO;
    private long incompleteAttendanceCount;
    private long draftCount;
    private long approvedCount;
    private long paidCount;

    public long getTotalEmployees() {
        return totalEmployees;
    }

    public void setTotalEmployees(long totalEmployees) {
        this.totalEmployees = totalEmployees;
    }

    public BigDecimal getTotalWorkingDays() {
        return totalWorkingDays;
    }

    public void setTotalWorkingDays(BigDecimal totalWorkingDays) {
        this.totalWorkingDays = totalWorkingDays;
    }

    public long getTotalOvertime() {
        return totalOvertime;
    }

    public void setTotalOvertime(long totalOvertime) {
        this.totalOvertime = totalOvertime;
    }

    public BigDecimal getTotalSalaryPayable() {
        return totalSalaryPayable;
    }

    public void setTotalSalaryPayable(BigDecimal totalSalaryPayable) {
        this.totalSalaryPayable = totalSalaryPayable;
    }

    public BigDecimal getTotalSalaryPaid() {
        return totalSalaryPaid;
    }

    public void setTotalSalaryPaid(BigDecimal totalSalaryPaid) {
        this.totalSalaryPaid = totalSalaryPaid;
    }

    public BigDecimal getPendingSalaryAmount() {
        return pendingSalaryAmount;
    }

    public void setPendingSalaryAmount(BigDecimal pendingSalaryAmount) {
        this.pendingSalaryAmount = pendingSalaryAmount;
    }

    public long getIncompleteAttendanceCount() {
        return incompleteAttendanceCount;
    }

    public void setIncompleteAttendanceCount(long incompleteAttendanceCount) {
        this.incompleteAttendanceCount = incompleteAttendanceCount;
    }

    public long getDraftCount() {
        return draftCount;
    }

    public void setDraftCount(long draftCount) {
        this.draftCount = draftCount;
    }

    public long getApprovedCount() {
        return approvedCount;
    }

    public void setApprovedCount(long approvedCount) {
        this.approvedCount = approvedCount;
    }

    public long getPaidCount() {
        return paidCount;
    }

    public void setPaidCount(long paidCount) {
        this.paidCount = paidCount;
    }
}
