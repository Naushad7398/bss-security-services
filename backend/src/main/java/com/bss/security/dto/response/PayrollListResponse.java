package com.bss.security.dto.response;

import java.util.List;

public class PayrollListResponse {

    private int year;
    private int month;
    private String monthName;
    private boolean policyConfigured;
    private PayrollPolicyResponse policy;
    private PayrollDashboardSummaryResponse summary;
    private List<PayrollResponse> payrolls;
    private List<String> guardsWithoutSalary;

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

    public boolean isPolicyConfigured() {
        return policyConfigured;
    }

    public void setPolicyConfigured(boolean policyConfigured) {
        this.policyConfigured = policyConfigured;
    }

    public PayrollPolicyResponse getPolicy() {
        return policy;
    }

    public void setPolicy(PayrollPolicyResponse policy) {
        this.policy = policy;
    }

    public PayrollDashboardSummaryResponse getSummary() {
        return summary;
    }

    public void setSummary(PayrollDashboardSummaryResponse summary) {
        this.summary = summary;
    }

    public List<PayrollResponse> getPayrolls() {
        return payrolls;
    }

    public void setPayrolls(List<PayrollResponse> payrolls) {
        this.payrolls = payrolls;
    }

    public List<String> getGuardsWithoutSalary() {
        return guardsWithoutSalary;
    }

    public void setGuardsWithoutSalary(List<String> guardsWithoutSalary) {
        this.guardsWithoutSalary = guardsWithoutSalary;
    }
}
