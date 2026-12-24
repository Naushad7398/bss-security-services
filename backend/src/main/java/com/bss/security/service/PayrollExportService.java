package com.bss.security.service;

import com.bss.security.dto.response.PayrollDashboardSummaryResponse;
import com.bss.security.dto.response.PayrollListResponse;
import com.bss.security.dto.response.PayrollResponse;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Generates Admin-only monthly payroll exports in UTF-8 CSV and native OOXML Excel (.xlsx) formats.
 */
@Service
public class PayrollExportService {

    private static final String[] HEADERS = {
            "Employee ID",
            "Employee Name",
            "Deployment Site",
            "Supervisor Name",
            "Monthly Salary (INR)",
            "Per Day Salary (INR)",
            "Present Days",
            "Absent Days",
            "Leave Days",
            "Half Days",
            "Total OT",
            "Payable Attendance Days",
            "Total Payable Days",
            "Working Salary (INR)",
            "OT Amount (INR)",
            "Total Earned Salary (INR)",
            "Payment Status",
            "Payment Date",
            "Payment Method",
            "Payment Reference",
            "Attendance Review Flag"
    };

    public byte[] exportMonthlyCsv(PayrollListResponse payrollList) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM for clean Excel compatibility
        sb.append(csvRow(HEADERS)).append("\r\n");

        List<PayrollResponse> rows = payrollList.getPayrolls() != null ? payrollList.getPayrolls() : List.of();
        for (PayrollResponse p : rows) {
            sb.append(csvRow(toRowStrings(p))).append("\r\n");
        }

        PayrollDashboardSummaryResponse s = payrollList.getSummary();
        if (s != null) {
            sb.append(csvRow(new String[]{
                    "TOTAL",
                    "Employees: " + s.getTotalEmployees(),
                    "",
                    "",
                    "",
                    "",
                    "",
                    "",
                    "",
                    "",
                    String.valueOf(s.getTotalOvertime()),
                    fmtMoney(s.getTotalWorkingDays()),
                    "",
                    "",
                    "",
                    fmtMoney(s.getTotalSalaryPayable()),
                    "Paid: " + fmtMoney(s.getTotalSalaryPaid()),
                    "Pending: " + fmtMoney(s.getPendingSalaryAmount()),
                    "",
                    "",
                    s.getIncompleteAttendanceCount() > 0 ? s.getIncompleteAttendanceCount() + " Incomplete" : "Complete"
            })).append("\r\n");
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportMonthlyExcelXlsx(PayrollListResponse payrollList) {
        String sheetXml = buildWorksheetXml(payrollList);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(out)) {

            writeZipEntry(zos, "[Content_Types].xml",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                      <Default Extension="xml" ContentType="application/xml"/>
                      <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                      <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                      <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    </Types>
                    """);

            writeZipEntry(zos, "_rels/.rels",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>
                    """);

            writeZipEntry(zos, "xl/_rels/workbook.xml.rels",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                      <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                    </Relationships>
                    """);

            writeZipEntry(zos, "xl/workbook.xml",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets>
                        <sheet name="Payroll Report" sheetId="1" r:id="rId1"/>
                      </sheets>
                    </workbook>
                    """);

            writeZipEntry(zos, "xl/styles.xml",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <fonts count="2">
                        <font><sz val="11"/><name val="Calibri"/></font>
                        <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                      </fonts>
                      <fills count="3">
                        <fill><patternFill patternType="none"/></fill>
                        <fill><patternFill patternType="gray125"/></fill>
                        <fill><patternFill patternType="solid"><fgColor rgb="FF0A192F"/></patternFill></fill>
                      </fills>
                      <borders count="1">
                        <border><left/><right/><top/><bottom/><diagonal/></border>
                      </borders>
                      <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                      <cellXfs count="2">
                        <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                        <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
                      </cellXfs>
                    </styleSheet>
                    """);

            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml);
            zos.finish();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to build Excel payroll workbook", ex);
        }
    }

    private String buildWorksheetXml(PayrollListResponse payrollList) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        xml.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>\n");

        int rowNum = 1;
        xml.append(xmlStringRow(rowNum++, 1, new String[]{
                "BSS Suraksha Services Pvt. Ltd. — Monthly Payroll Report (" + payrollList.getMonthName() + ")"
        }));
        xml.append(xmlStringRow(rowNum++, 1, HEADERS));

        List<PayrollResponse> rows = payrollList.getPayrolls() != null ? payrollList.getPayrolls() : List.of();
        for (PayrollResponse p : rows) {
            xml.append(xmlPayrollRow(rowNum++, p));
        }

        xml.append("</sheetData></worksheet>");
        return xml.toString();
    }

    private String xmlStringRow(int rowNum, int styleIdx, String[] values) {
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\">");
        for (int c = 0; c < values.length; c++) {
            String cellRef = colName(c) + rowNum;
            sb.append("<c r=\"").append(cellRef).append("\" s=\"").append(styleIdx)
                    .append("\" t=\"inlineStr\"><is><t>")
                    .append(escapeXml(values[c])).append("</t></is></c>");
        }
        sb.append("</row>\n");
        return sb.toString();
    }

    private String xmlPayrollRow(int rowNum, PayrollResponse p) {
        String[] vals = toRowStrings(p);
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\">");
        for (int c = 0; c < vals.length; c++) {
            String cellRef = colName(c) + rowNum;
            boolean numericCol = (c >= 4 && c <= 15);
            if (numericCol && vals[c] != null && !vals[c].isBlank()) {
                sb.append("<c r=\"").append(cellRef).append("\"><v>").append(vals[c]).append("</v></c>");
            } else {
                sb.append("<c r=\"").append(cellRef).append("\" t=\"inlineStr\"><is><t>")
                        .append(escapeXml(vals[c])).append("</t></is></c>");
            }
        }
        sb.append("</row>\n");
        return sb.toString();
    }

    private String[] toRowStrings(PayrollResponse p) {
        return new String[]{
                safe(p.getEmployeeId()),
                safe(p.getGuardName()),
                safe(p.getDeploymentSite()),
                safe(p.getSupervisorName(), "Unassigned"),
                fmtMoney(p.getMonthlySalary()),
                fmtMoney(p.getPerDaySalary()),
                String.valueOf(p.getPresentDays()),
                String.valueOf(p.getAbsentDays()),
                String.valueOf(p.getLeaveDays()),
                String.valueOf(p.getHalfDayCount()),
                String.valueOf(p.getTotalOt()),
                fmtMoney(p.getPayableAttendanceDays()),
                fmtMoney(p.getTotalPayableDays()),
                fmtMoney(p.getWorkingSalary()),
                fmtMoney(p.getOtAmount()),
                fmtMoney(p.getTotalEarnedSalary()),
                p.getStatus() != null ? p.getStatus().name() : "",
                p.getPaymentDate() != null ? p.getPaymentDate().toString() : "",
                safe(p.getPaymentMethod(), ""),
                safe(p.getPaymentReferenceNumber(), ""),
                p.isIncompleteAttendance() ? "Incomplete (" + p.getMissingAttendanceDays() + " missing)" : "Complete"
        };
    }

    private void writeZipEntry(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private String csvRow(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            String val = fields[i] != null ? fields[i] : "";
            // Prevent CSV formula injection while keeping valid negative numbers intact
            if (!val.isEmpty() && (val.startsWith("=") || val.startsWith("+") || val.startsWith("@"))) {
                val = "'" + val;
            }
            String escaped = val.replace("\"", "\"\"");
            sb.append('"').append(escaped).append('"');
        }
        return sb.toString();
    }

    private String colName(int idx) {
        StringBuilder sb = new StringBuilder();
        int n = idx;
        while (n >= 0) {
            sb.insert(0, (char) ('A' + (n % 26)));
            n = (n / 26) - 1;
        }
        return sb.toString();
    }

    private String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private String fmtMoney(BigDecimal val) {
        return val != null ? val.toPlainString() : "0.00";
    }

    private String safe(String s) {
        return s != null ? s : "";
    }

    private String safe(String s, String fallback) {
        return s != null && !s.isBlank() ? s : fallback;
    }
}
