package com.bss.security.dto.response;

import com.bss.security.entity.PayrollStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PayrollResponse {

    private Long id;
    private Long guardId;
    private int payrollYear;
    private int payrollMonth;
    private String monthName;
    private PayrollStatus status;

    private String employeeId;
    private String guardName;
    private String deploymentSite;
    private String designation;
    private Long supervisorId;
    private String supervisorName;
    private LocalDate joiningDate;

    private BigDecimal monthlySalary;
    private BigDecimal perDaySalary;
    private int salaryDivisor;
    private BigDecimal leavePayFactor;
    private BigDecimal halfDayPayFactor;
    private BigDecimal paidHolidayPayFactor;
    private BigDecimal overtimeDayMultiplier;

    private int expectedDays;
    private int presentDays;
    private int absentDays;
    private int leaveDays;
    private int halfDayCount;
    private int paidHolidayDays;
    private int totalOt;
    private int missingAttendanceDays;
    private boolean incompleteAttendance;
    private BigDecimal payableAttendanceDays;
    private BigDecimal totalPayableDays;

    private BigDecimal workingSalary;
    private BigDecimal otAmount;
    private BigDecimal totalEarnedSalary;

    private String reviewNotes;
    private LocalDateTime calculatedAt;
    private LocalDateTime approvedAt;
    private String approvedByAdminName;
    private LocalDate paymentDate;
    private String paymentMethod;
    private String paymentReferenceNumber;
    private String paymentNotes;
    private LocalDateTime paidAt;
    private String paidByAdminName;

    private List<PayrollDailyBreakdownItem> dailyBreakdown;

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

    public int getPayrollYear() {
        return payrollYear;
    }

    public void setPayrollYear(int payrollYear) {
        this.payrollYear = payrollYear;
    }

    public int getPayrollMonth() {
        return payrollMonth;
    }

    public void setPayrollMonth(int payrollMonth) {
        this.payrollMonth = payrollMonth;
    }

    public String getMonthName() {
        return monthName;
    }

    public void setMonthName(String monthName) {
        this.monthName = monthName;
    }

    public PayrollStatus getStatus() {
        return status;
    }

    public void setStatus(PayrollStatus status) {
        this.status = status;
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

    public String getDeploymentSite() {
        return deploymentSite;
    }

    public void setDeploymentSite(String deploymentSite) {
        this.deploymentSite = deploymentSite;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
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

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    public BigDecimal getMonthlySalary() {
        return monthlySalary;
    }

    public void setMonthlySalary(BigDecimal monthlySalary) {
        this.monthlySalary = monthlySalary;
    }

    public BigDecimal getPerDaySalary() {
        return perDaySalary;
    }

    public void setPerDaySalary(BigDecimal perDaySalary) {
        this.perDaySalary = perDaySalary;
    }

    public int getSalaryDivisor() {
        return salaryDivisor;
    }

    public void setSalaryDivisor(int salaryDivisor) {
        this.salaryDivisor = salaryDivisor;
    }

    public BigDecimal getLeavePayFactor() {
        return leavePayFactor;
    }

    public void setLeavePayFactor(BigDecimal leavePayFactor) {
        this.leavePayFactor = leavePayFactor;
    }

    public BigDecimal getHalfDayPayFactor() {
        return halfDayPayFactor;
    }

    public void setHalfDayPayFactor(BigDecimal halfDayPayFactor) {
        this.halfDayPayFactor = halfDayPayFactor;
    }

    public BigDecimal getPaidHolidayPayFactor() {
        return paidHolidayPayFactor;
    }

    public void setPaidHolidayPayFactor(BigDecimal paidHolidayPayFactor) {
        this.paidHolidayPayFactor = paidHolidayPayFactor;
    }

    public BigDecimal getOvertimeDayMultiplier() {
        return overtimeDayMultiplier;
    }

    public void setOvertimeDayMultiplier(BigDecimal overtimeDayMultiplier) {
        this.overtimeDayMultiplier = overtimeDayMultiplier;
    }

    public int getExpectedDays() {
        return expectedDays;
    }

    public void setExpectedDays(int expectedDays) {
        this.expectedDays = expectedDays;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public void setPresentDays(int presentDays) {
        this.presentDays = presentDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    public void setAbsentDays(int absentDays) {
        this.absentDays = absentDays;
    }

    public int getLeaveDays() {
        return leaveDays;
    }

    public void setLeaveDays(int leaveDays) {
        this.leaveDays = leaveDays;
    }

    public int getHalfDayCount() {
        return halfDayCount;
    }

    public void setHalfDayCount(int halfDayCount) {
        this.halfDayCount = halfDayCount;
    }

    public int getPaidHolidayDays() {
        return paidHolidayDays;
    }

    public void setPaidHolidayDays(int paidHolidayDays) {
        this.paidHolidayDays = paidHolidayDays;
    }

    public int getTotalOt() {
        return totalOt;
    }

    public void setTotalOt(int totalOt) {
        this.totalOt = totalOt;
    }

    public int getMissingAttendanceDays() {
        return missingAttendanceDays;
    }

    public void setMissingAttendanceDays(int missingAttendanceDays) {
        this.missingAttendanceDays = missingAttendanceDays;
    }

    public boolean isIncompleteAttendance() {
        return incompleteAttendance;
    }

    public void setIncompleteAttendance(boolean incompleteAttendance) {
        this.incompleteAttendance = incompleteAttendance;
    }

    public BigDecimal getPayableAttendanceDays() {
        return payableAttendanceDays;
    }

    public void setPayableAttendanceDays(BigDecimal payableAttendanceDays) {
        this.payableAttendanceDays = payableAttendanceDays;
    }

    public BigDecimal getTotalPayableDays() {
        return totalPayableDays;
    }

    public void setTotalPayableDays(BigDecimal totalPayableDays) {
        this.totalPayableDays = totalPayableDays;
    }

    public BigDecimal getWorkingSalary() {
        return workingSalary;
    }

    public void setWorkingSalary(BigDecimal workingSalary) {
        this.workingSalary = workingSalary;
    }

    public BigDecimal getOtAmount() {
        return otAmount;
    }

    public void setOtAmount(BigDecimal otAmount) {
        this.otAmount = otAmount;
    }

    public BigDecimal getTotalEarnedSalary() {
        return totalEarnedSalary;
    }

    public void setTotalEarnedSalary(BigDecimal totalEarnedSalary) {
        this.totalEarnedSalary = totalEarnedSalary;
    }

    public String getReviewNotes() {
        return reviewNotes;
    }

    public void setReviewNotes(String reviewNotes) {
        this.reviewNotes = reviewNotes;
    }

    public LocalDateTime getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(LocalDateTime calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public String getApprovedByAdminName() {
        return approvedByAdminName;
    }

    public void setApprovedByAdminName(String approvedByAdminName) {
        this.approvedByAdminName = approvedByAdminName;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentReferenceNumber() {
        return paymentReferenceNumber;
    }

    public void setPaymentReferenceNumber(String paymentReferenceNumber) {
        this.paymentReferenceNumber = paymentReferenceNumber;
    }

    public String getPaymentNotes() {
        return paymentNotes;
    }

    public void setPaymentNotes(String paymentNotes) {
        this.paymentNotes = paymentNotes;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getPaidByAdminName() {
        return paidByAdminName;
    }

    public void setPaidByAdminName(String paidByAdminName) {
        this.paidByAdminName = paidByAdminName;
    }

    public List<PayrollDailyBreakdownItem> getDailyBreakdown() {
        return dailyBreakdown;
    }

    public void setDailyBreakdown(List<PayrollDailyBreakdownItem> dailyBreakdown) {
        this.dailyBreakdown = dailyBreakdown;
    }
}
