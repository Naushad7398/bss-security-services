package com.bss.security.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SaveEmployeeSalaryRequest {

    @NotNull(message = "Security guard ID is required")
    private Long guardId;

    @NotNull(message = "Monthly salary is required")
    @DecimalMin(value = "0.01", message = "Monthly salary must be greater than zero")
    @Digits(integer = 10, fraction = 2, message = "Monthly salary must have up to 10 digits and 2 decimal places")
    private BigDecimal monthlySalary;

    @NotNull(message = "Effective from date is required")
    private LocalDate effectiveFrom;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;

    public Long getGuardId() {
        return guardId;
    }

    public void setGuardId(Long guardId) {
        this.guardId = guardId;
    }

    public BigDecimal getMonthlySalary() {
        return monthlySalary;
    }

    public void setMonthlySalary(BigDecimal monthlySalary) {
        this.monthlySalary = monthlySalary;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
