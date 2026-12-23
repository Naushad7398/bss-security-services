package com.bss.security.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class ConfigurePayrollPolicyRequest {

    @Size(max = 120, message = "Policy name must not exceed 120 characters")
    private String policyName;

    @NotNull(message = "Monthly salary divisor is required")
    @Min(value = 1, message = "Salary divisor must be at least 1")
    @Max(value = 31, message = "Salary divisor cannot exceed 31")
    private Integer salaryDivisor = 30;

    @NotNull(message = "Leave pay factor is required")
    @DecimalMin(value = "0.00", message = "Leave pay factor must be at least 0.00")
    @DecimalMax(value = "2.00", message = "Leave pay factor cannot exceed 2.00")
    private BigDecimal leavePayFactor;

    @NotNull(message = "Half-day pay factor is required")
    @DecimalMin(value = "0.00", message = "Half-day pay factor must be at least 0.00")
    @DecimalMax(value = "1.00", message = "Half-day pay factor cannot exceed 1.00")
    private BigDecimal halfDayPayFactor;

    @NotNull(message = "Paid holiday pay factor is required")
    @DecimalMin(value = "0.00", message = "Paid holiday pay factor must be at least 0.00")
    @DecimalMax(value = "2.00", message = "Paid holiday pay factor cannot exceed 2.00")
    private BigDecimal paidHolidayPayFactor;

    @NotNull(message = "Default paid holidays count is required")
    @Min(value = 0, message = "Default paid holidays cannot be negative")
    @Max(value = 31, message = "Default paid holidays cannot exceed 31")
    private Integer defaultPaidHolidays = 0;

    @NotNull(message = "Overtime day multiplier is required")
    @DecimalMin(value = "0.00", message = "Overtime day multiplier must be at least 0.00")
    @DecimalMax(value = "3.00", message = "Overtime day multiplier cannot exceed 3.00")
    private BigDecimal overtimeDayMultiplier;

    @Size(max = 1000, message = "Statutory overtime rule note must not exceed 1000 characters")
    private String statutoryOtRuleNote;

    public String getPolicyName() {
        return policyName;
    }

    public void setPolicyName(String policyName) {
        this.policyName = policyName;
    }

    public Integer getSalaryDivisor() {
        return salaryDivisor;
    }

    public void setSalaryDivisor(Integer salaryDivisor) {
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

    public Integer getDefaultPaidHolidays() {
        return defaultPaidHolidays;
    }

    public void setDefaultPaidHolidays(Integer defaultPaidHolidays) {
        this.defaultPaidHolidays = defaultPaidHolidays;
    }

    public BigDecimal getOvertimeDayMultiplier() {
        return overtimeDayMultiplier;
    }

    public void setOvertimeDayMultiplier(BigDecimal overtimeDayMultiplier) {
        this.overtimeDayMultiplier = overtimeDayMultiplier;
    }

    public String getStatutoryOtRuleNote() {
        return statutoryOtRuleNote;
    }

    public void setStatutoryOtRuleNote(String statutoryOtRuleNote) {
        this.statutoryOtRuleNote = statutoryOtRuleNote;
    }
}
