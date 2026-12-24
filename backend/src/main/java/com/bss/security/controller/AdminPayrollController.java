package com.bss.security.controller;

import com.bss.security.dto.request.ApprovePayrollRequest;
import com.bss.security.dto.request.ConfigurePayrollPolicyRequest;
import com.bss.security.dto.request.GeneratePayrollRequest;
import com.bss.security.dto.request.MarkPayrollPaidRequest;
import com.bss.security.dto.response.*;
import com.bss.security.entity.Payroll;
import com.bss.security.entity.PayrollStatus;
import com.bss.security.exception.BadRequestException;
import com.bss.security.security.UserPrincipal;
import com.bss.security.service.PayrollExportService;
import com.bss.security.service.PayrollService;
import com.bss.security.service.SalarySlipPdfService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/payroll")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPayrollController {

    private final PayrollService payrollService;
    private final SalarySlipPdfService salarySlipPdfService;
    private final PayrollExportService payrollExportService;

    public AdminPayrollController(PayrollService payrollService,
                                  SalarySlipPdfService salarySlipPdfService,
                                  PayrollExportService payrollExportService) {
        this.payrollService = payrollService;
        this.salarySlipPdfService = salarySlipPdfService;
        this.payrollExportService = payrollExportService;
    }

    @GetMapping("/policy")
    public ResponseEntity<PayrollPolicyResponse> getPayrollPolicy() {
        return ResponseEntity.ok(payrollService.getPayrollPolicy());
    }

    @PutMapping("/policy")
    public ResponseEntity<PayrollPolicyResponse> configurePayrollPolicy(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody ConfigurePayrollPolicyRequest request) {
        return ResponseEntity.ok(payrollService.configurePayrollPolicy(currentUser.getId(), request));
    }

    @GetMapping
    public ResponseEntity<PayrollListResponse> getMonthlyPayroll(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String employeeName,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) Long supervisorId,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) PayrollStatus status) {
        return ResponseEntity.ok(payrollService.getMonthlyPayrollDashboard(
                year, month, employeeName, employeeId, supervisorId, site, status));
    }

    @PostMapping
    public ResponseEntity<PayrollResponse> createGuardPayroll(
            @Valid @RequestBody GeneratePayrollRequest request) {
        PayrollResponse created = payrollService.createGuardDraftPayroll(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PostMapping("/generate")
    public ResponseEntity<PayrollGenerationResultResponse> generateMonthlyPayroll(
            @Valid @RequestBody GeneratePayrollRequest request) {
        return ResponseEntity.ok(payrollService.generateOrRefreshMonthlyPayroll(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PayrollResponse> getPayrollDetails(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.getPayrollDetails(id));
    }

    @PostMapping("/{id}/recalculate")
    public ResponseEntity<PayrollResponse> recalculateDraftPayroll(
            @PathVariable Long id,
            @RequestParam(required = false) Integer paidHolidayDays) {
        return ResponseEntity.ok(payrollService.recalculateDraftPayroll(id, paidHolidayDays));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<PayrollResponse> approvePayroll(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody(required = false) ApprovePayrollRequest request) {
        return ResponseEntity.ok(payrollService.approvePayroll(id, currentUser.getId(), request));
    }

    @PatchMapping("/{id}/mark-paid")
    public ResponseEntity<PayrollResponse> markPayrollPaid(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody MarkPayrollPaidRequest request) {
        return ResponseEntity.ok(payrollService.markPayrollPaid(id, currentUser.getId(), request));
    }

    @GetMapping("/{id}/slip")
    public ResponseEntity<byte[]> downloadSalarySlipPdf(@PathVariable Long id) {
        Payroll payroll = payrollService.getPayrollEntityForExport(id);
        byte[] pdfBytes = salarySlipPdfService.generateSalarySlipPdf(payroll);
        String safeEmp = payroll.getEmployeeIdSnapshot().replaceAll("[^a-zA-Z0-9_-]", "_");
        String filename = String.format("salary_slip_%s_%d_%02d.pdf",
                safeEmp, payroll.getPayrollYear(), payroll.getPayrollMonth());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdfBytes);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportMonthlyPayroll(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String employeeName,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) Long supervisorId,
            @RequestParam(required = false) String site,
            @RequestParam(required = false) PayrollStatus status,
            @RequestParam(defaultValue = "xlsx") String format) {

        PayrollListResponse data = payrollService.getMonthlyPayrollDashboard(
                year, month, employeeName, employeeId, supervisorId, site, status);

        String normalized = format != null ? format.trim().toLowerCase() : "xlsx";
        if ("csv".equals(normalized)) {
            byte[] csvBytes = payrollExportService.exportMonthlyCsv(data);
            String filename = String.format("bss_payroll_%d_%02d.csv", data.getYear(), data.getMonth());
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(csvBytes);
        } else if ("xlsx".equals(normalized) || "excel".equals(normalized)) {
            byte[] xlsxBytes = payrollExportService.exportMonthlyExcelXlsx(data);
            String filename = String.format("bss_payroll_%d_%02d.xlsx", data.getYear(), data.getMonth());
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .contentType(MediaType.parseMediaType(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(xlsxBytes);
        } else {
            throw new BadRequestException("Unsupported export format '" + format + "'. Use 'xlsx' or 'csv'.");
        }
    }
}
