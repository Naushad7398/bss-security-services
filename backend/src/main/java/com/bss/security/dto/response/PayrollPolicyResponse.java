package com.bss.security.dto.response;

import com.bss.security.entity.PayrollPolicy;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PayrollPolicyResponse {

    private Long id;
    private String policyName;
    private int salaryDivisor;
    private BigDecimal leavePayFactor;
    private BigDecimal halfDayPayFactor;
    private BigDecimal paidHolidayPayFactor;
    private int defaultPaidHolidays;
    private BigDecimal overtimeDayMultiplier;
    private String statutoryOtRuleNote;
    private boolean configured;
    private String configuredByAdminName;
    private LocalDateTime configuredAt;

    public static PayrollPolicyResponse fromEntity(PayrollPolicy policy) {
        PayrollPolicyResponse dto = new PayrollPolicyResponse();
        dto.setId(policy.getId());
        dto.setPolicyName(policy.getPolicyName());
        dto.setSalaryDivisor(policy.getSalaryDivisor());
        dto.setLeavePayFactor(policy.getLeavePayFactor());
        dto.setHalfDayPayFactor(policy.getHalfDayPayFactor());
        dto.setPaidHolidayPayFactor(policy.getPaidHolidayPayFactor());
        dto.setDefaultPaidHolidays(policy.getDefaultPaidHolidays());
        dto.setOvertimeDayMultiplier(policy.getOvertimeDayMultiplier());
        dto.setStatutoryOtRuleNote(policy.getStatutoryOtRuleNote());
        dto.setConfigured(policy.isConfigured());
        dto.setConfiguredByAdminName(
                policy.getConfiguredByAdmin() != null ? policy.getConfiguredByAdmin().getFullName() : null);
        dto.setConfiguredAt(policy.getConfiguredAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPolicyName() {
        return policyName;
    }

    public void setPolicyName(String policyName) {
        this.policyName = policyName;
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

    public int getDefaultPaidHolidays() {
        return defaultPaidHolidays;
    }

    public void setDefaultPaidHolidays(int defaultPaidHolidays) {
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

    public boolean isConfigured() {
        return configured;
    }

    public void setConfigured(boolean configured) {
        this.configured = configured;
    }

    public String getConfiguredByAdminName() {
        return configuredByAdminName;
    }

    public void setConfiguredByAdminName(String configuredByAdminName) {
        this.configuredByAdminName = configuredByAdminName;
    }

    public LocalDateTime getConfiguredAt() {
        return configuredAt;
    }

    public void setConfiguredAt(LocalDateTime configuredAt) {
        this.configuredAt = configuredAt;
    }
}
