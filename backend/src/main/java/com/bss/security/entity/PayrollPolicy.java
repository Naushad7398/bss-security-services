package com.bss.security.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll_policies")
public class PayrollPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_name", nullable = false, length = 120)
    private String policyName = "BSS Standard Guard Payroll Policy";

    @Column(name = "salary_divisor", nullable = false)
    private int salaryDivisor = 30;

    @Column(name = "leave_pay_factor", nullable = false, precision = 5, scale = 2)
    private BigDecimal leavePayFactor = new BigDecimal("0.00");

    @Column(name = "half_day_pay_factor", nullable = false, precision = 5, scale = 2)
    private BigDecimal halfDayPayFactor = new BigDecimal("0.50");

    @Column(name = "paid_holiday_pay_factor", nullable = false, precision = 5, scale = 2)
    private BigDecimal paidHolidayPayFactor = new BigDecimal("1.00");

    @Column(name = "default_paid_holidays", nullable = false)
    private int defaultPaidHolidays = 0;

    @Column(name = "overtime_day_multiplier", nullable = false, precision = 5, scale = 2)
    private BigDecimal overtimeDayMultiplier = new BigDecimal("1.00");

    @Column(name = "statutory_ot_rule_note", columnDefinition = "TEXT")
    private String statutoryOtRuleNote;

    @Column(name = "configured", nullable = false)
    private boolean configured = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "configured_by_admin_id")
    private User configuredByAdmin;

    @Column(name = "configured_at")
    private LocalDateTime configuredAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public PayrollPolicy() {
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

    public User getConfiguredByAdmin() {
        return configuredByAdmin;
    }

    public void setConfiguredByAdmin(User configuredByAdmin) {
        this.configuredByAdmin = configuredByAdmin;
    }

    public LocalDateTime getConfiguredAt() {
        return configuredAt;
    }

    public void setConfiguredAt(LocalDateTime configuredAt) {
        this.configuredAt = configuredAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
