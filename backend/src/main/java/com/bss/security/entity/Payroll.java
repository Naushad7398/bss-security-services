package com.bss.security.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "payrolls",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_guard_month_year", columnNames = {"guard_id", "payroll_year", "payroll_month"})
    },
    indexes = {
        @Index(name = "idx_payroll_period", columnList = "payroll_year, payroll_month"),
        @Index(name = "idx_payroll_status", columnList = "status"),
        @Index(name = "idx_payroll_guard", columnList = "guard_id")
    }
)
public class Payroll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guard_id", nullable = false)
    private SecurityGuard guard;

    @Column(name = "payroll_year", nullable = false)
    private int payrollYear;

    @Column(name = "payroll_month", nullable = false)
    private int payrollMonth;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PayrollStatus status = PayrollStatus.DRAFT;

    // Guard & Supervisor Snapshots (frozen on approval/payment)
    @Column(name = "employee_id_snapshot", nullable = false, length = 50)
    private String employeeIdSnapshot;

    @Column(name = "guard_name_snapshot", nullable = false, length = 150)
    private String guardNameSnapshot;

    @Column(name = "deployment_site_snapshot", nullable = false, length = 200)
    private String deploymentSiteSnapshot;

    @Column(name = "designation_snapshot", length = 150)
    private String designationSnapshot;

    @Column(name = "supervisor_id_snapshot")
    private Long supervisorIdSnapshot;

    @Column(name = "supervisor_name_snapshot", length = 150)
    private String supervisorNameSnapshot;

    @Column(name = "joining_date_snapshot", nullable = false)
    private LocalDate joiningDateSnapshot;

    // Salary & Policy Snapshots
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_salary_id")
    private EmployeeSalary employeeSalary;

    @Column(name = "monthly_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlySalary;

    @Column(name = "per_day_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal perDaySalary;

    @Column(name = "salary_divisor", nullable = false)
    private int salaryDivisor = 30;

    @Column(name = "leave_pay_factor", nullable = false, precision = 5, scale = 2)
    private BigDecimal leavePayFactor;

    @Column(name = "half_day_pay_factor", nullable = false, precision = 5, scale = 2)
    private BigDecimal halfDayPayFactor;

    @Column(name = "paid_holiday_pay_factor", nullable = false, precision = 5, scale = 2)
    private BigDecimal paidHolidayPayFactor;

    @Column(name = "overtime_day_multiplier", nullable = false, precision = 5, scale = 2)
    private BigDecimal overtimeDayMultiplier;

    // Attendance & OT Snapshots
    @Column(name = "expected_days", nullable = false)
    private int expectedDays;

    @Column(name = "present_days", nullable = false)
    private int presentDays;

    @Column(name = "absent_days", nullable = false)
    private int absentDays;

    @Column(name = "leave_days", nullable = false)
    private int leaveDays;

    @Column(name = "half_day_count", nullable = false)
    private int halfDayCount;

    @Column(name = "paid_holiday_days", nullable = false)
    private int paidHolidayDays = 0;

    @Column(name = "total_ot", nullable = false)
    private int totalOt;

    @Column(name = "missing_attendance_days", nullable = false)
    private int missingAttendanceDays;

    @Column(name = "incomplete_attendance", nullable = false)
    private boolean incompleteAttendance = false;

    @Column(name = "payable_attendance_days", nullable = false, precision = 8, scale = 2)
    private BigDecimal payableAttendanceDays;

    @Column(name = "total_payable_days", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalPayableDays;

    // Monetary Snapshots
    @Column(name = "working_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal workingSalary;

    @Column(name = "ot_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal otAmount;

    @Column(name = "total_earned_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalEarnedSalary;

    // Frozen Date-wise Breakdown & Audit Trail
    @Column(name = "attendance_breakdown_json", columnDefinition = "TEXT")
    private String attendanceBreakdownJson;

    @Column(name = "review_notes", columnDefinition = "TEXT")
    private String reviewNotes;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_admin_id")
    private User approvedByAdmin;

    @Column(name = "payment_date")
    private LocalDate paymentDate;

    @Column(name = "payment_method", length = 50)
    private String paymentMethod;

    @Column(name = "payment_reference_number", length = 120)
    private String paymentReferenceNumber;

    @Column(name = "payment_notes", columnDefinition = "TEXT")
    private String paymentNotes;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paid_by_admin_id")
    private User paidByAdmin;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Payroll() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public SecurityGuard getGuard() {
        return guard;
    }

    public void setGuard(SecurityGuard guard) {
        this.guard = guard;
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

    public PayrollStatus getStatus() {
        return status;
    }

    public void setStatus(PayrollStatus status) {
        this.status = status;
    }

    public String getEmployeeIdSnapshot() {
        return employeeIdSnapshot;
    }

    public void setEmployeeIdSnapshot(String employeeIdSnapshot) {
        this.employeeIdSnapshot = employeeIdSnapshot;
    }

    public String getGuardNameSnapshot() {
        return guardNameSnapshot;
    }

    public void setGuardNameSnapshot(String guardNameSnapshot) {
        this.guardNameSnapshot = guardNameSnapshot;
    }

    public String getDeploymentSiteSnapshot() {
        return deploymentSiteSnapshot;
    }

    public void setDeploymentSiteSnapshot(String deploymentSiteSnapshot) {
        this.deploymentSiteSnapshot = deploymentSiteSnapshot;
    }

    public String getDesignationSnapshot() {
        return designationSnapshot;
    }

    public void setDesignationSnapshot(String designationSnapshot) {
        this.designationSnapshot = designationSnapshot;
    }

    public Long getSupervisorIdSnapshot() {
        return supervisorIdSnapshot;
    }

    public void setSupervisorIdSnapshot(Long supervisorIdSnapshot) {
        this.supervisorIdSnapshot = supervisorIdSnapshot;
    }

    public String getSupervisorNameSnapshot() {
        return supervisorNameSnapshot;
    }

    public void setSupervisorNameSnapshot(String supervisorNameSnapshot) {
        this.supervisorNameSnapshot = supervisorNameSnapshot;
    }

    public LocalDate getJoiningDateSnapshot() {
        return joiningDateSnapshot;
    }

    public void setJoiningDateSnapshot(LocalDate joiningDateSnapshot) {
        this.joiningDateSnapshot = joiningDateSnapshot;
    }

    public EmployeeSalary getEmployeeSalary() {
        return employeeSalary;
    }

    public void setEmployeeSalary(EmployeeSalary employeeSalary) {
        this.employeeSalary = employeeSalary;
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

    public String getAttendanceBreakdownJson() {
        return attendanceBreakdownJson;
    }

    public void setAttendanceBreakdownJson(String attendanceBreakdownJson) {
        this.attendanceBreakdownJson = attendanceBreakdownJson;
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

    public User getApprovedByAdmin() {
        return approvedByAdmin;
    }

    public void setApprovedByAdmin(User approvedByAdmin) {
        this.approvedByAdmin = approvedByAdmin;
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

    public User getPaidByAdmin() {
        return paidByAdmin;
    }

    public void setPaidByAdmin(User paidByAdmin) {
        this.paidByAdmin = paidByAdmin;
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
