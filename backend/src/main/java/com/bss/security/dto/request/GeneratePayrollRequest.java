package com.bss.security.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class GeneratePayrollRequest {

    @NotNull(message = "Payroll year is required")
    @Min(value = 2000, message = "Year must be between 2000 and 2100")
    @Max(value = 2100, message = "Year must be between 2000 and 2100")
    private Integer year;

    @NotNull(message = "Payroll month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    private Integer month;

    private Long guardId;

    @Min(value = 0, message = "Paid holidays cannot be negative")
    @Max(value = 31, message = "Paid holidays cannot exceed 31")
    private Integer paidHolidayDays;

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public Integer getMonth() {
        return month;
    }

    public void setMonth(Integer month) {
        this.month = month;
    }

    public Long getGuardId() {
        return guardId;
    }

    public void setGuardId(Long guardId) {
        this.guardId = guardId;
    }

    public Integer getPaidHolidayDays() {
        return paidHolidayDays;
    }

    public void setPaidHolidayDays(Integer paidHolidayDays) {
        this.paidHolidayDays = paidHolidayDays;
    }
}
