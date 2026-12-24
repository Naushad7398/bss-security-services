package com.bss.security.service;

import com.bss.security.entity.Payroll;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;

/**
 * Self-contained PDF 1.4 salary slip generator embedding the BSS logo image XObject,
 * structured corporate header, salary & OT earnings summary, and authorized signature block.
 */
@Service
public class SalarySlipPdfService {

    private static final float PAGE_WIDTH = 595f;
    private static final float PAGE_HEIGHT = 842f;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public byte[] generateSalarySlipPdf(Payroll payroll) {
        StringBuilder stream = new StringBuilder();
        LogoImageData logo = loadScaledLogo(64, 64);

        // Navy Header Banner
        stream.append("0.039 0.098 0.184 rg\n");
        stream.append("36 732 523 82 re f\n");
        // Amber Accent Strip
        stream.append("0.961 0.620 0.043 rg\n");
        stream.append("36 728 523 4 re f\n");

        // Logo inside banner
        if (logo != null) {
            stream.append("q\n");
            stream.append("56 0 0 56 48 745 cm\n");
            stream.append("/ImLogo Do\n");
            stream.append("Q\n");
        }

        float textX = logo != null ? 116f : 50f;
        addText(stream, "F2", 15, 1, 1, 1, textX, 784, "BSS SURAKSHA SERVICES PVT. LTD.");
        addText(stream, "F1", 9, 0.961f, 0.78f, 0.25f, textX, 767, "PSARA COMPLIANT MANNED GUARDING & CORPORATE SECURITY");
        addText(stream, "F1", 8.5f, 0.82f, 0.86f, 0.92f, textX, 750, "Gorakhpur, Uttar Pradesh | Contact: +91 96641 54689");

        addText(stream, "F2", 13, 1, 1, 1, 432, 782, "SALARY SLIP");
        String monthLabel = YearMonth.of(payroll.getPayrollYear(), payroll.getPayrollMonth())
                .getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + payroll.getPayrollYear();
        addText(stream, "F1", 9.5f, 0.961f, 0.78f, 0.25f, 432, 765, monthLabel);
        addText(stream, "F2", 9, 0.90f, 0.95f, 1, 432, 749, "STATUS: " + payroll.getStatus().name());

        // Employee & Period Details Box
        drawOutlineRect(stream, 36, 594, 523, 120, 0.84f, 0.87f, 0.91f);
        stream.append("0.96 0.97 0.99 rg 36 690 523 24 re f\n");
        addText(stream, "F2", 10, 0.039f, 0.098f, 0.184f, 48, 698, "EMPLOYEE & DEPLOYMENT DETAILS");

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 48, 668, "Employee ID:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 145, 668, safeText(payroll.getEmployeeIdSnapshot()));

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 305, 668, "Employee Name:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 400, 668, truncate(safeText(payroll.getGuardNameSnapshot()), 28));

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 48, 646, "Deployment Site:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 145, 646, truncate(safeText(payroll.getDeploymentSiteSnapshot()), 28));

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 305, 646, "Designation:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 400, 646, truncate(safeText(payroll.getDesignationSnapshot(), "Security Guard"), 26));

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 48, 624, "Salary Period:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 145, 624, monthLabel);

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 305, 624, "Supervisor:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 400, 624, truncate(safeText(payroll.getSupervisorNameSnapshot(), "Unassigned"), 26));

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 48, 604, "Joining Date:");
        addText(stream, "F1", 9.5f, 0.08f, 0.10f, 0.14f, 145, 604,
                payroll.getJoiningDateSnapshot() != null ? payroll.getJoiningDateSnapshot().format(DATE_FMT) : "N/A");

        addText(stream, "F2", 9, 0.35f, 0.40f, 0.48f, 305, 604, "Payment Status:");
        addText(stream, "F2", 9.5f, 0.039f, 0.098f, 0.184f, 400, 604, payroll.getStatus().name());

        // Attendance & Earnings Table
        drawOutlineRect(stream, 36, 260, 523, 316, 0.84f, 0.87f, 0.91f);
        stream.append("0.039 0.098 0.184 rg 36 550 523 26 re f\n");
        addText(stream, "F2", 9.5f, 1, 1, 1, 48, 559, "ATTENDANCE, OVERTIME & SALARY CALCULATION BREAKDOWN");

        List<String[]> rows = List.of(
                new String[]{"Monthly Salary Rate (30-Day Divisor Base)", formatMoney(payroll.getMonthlySalary())},
                new String[]{"Per Day Salary (Monthly Salary / " + payroll.getSalaryDivisor() + ")", formatMoney(payroll.getPerDaySalary())},
                new String[]{"Present Days", String.valueOf(payroll.getPresentDays()) + " day(s)"},
                new String[]{"Absent Days / Unpaid Leave Days / Half Days",
                        payroll.getAbsentDays() + " Absent | " + payroll.getLeaveDays() + " Leave | " + payroll.getHalfDayCount() + " Half Day"},
                new String[]{"Working Days (Payable Attendance Days)", formatDecimal(payroll.getPayableAttendanceDays()) + " day(s)"},
                new String[]{"Working Salary (Monthly Salary x Payable Attendance Days / 30)", formatMoney(payroll.getWorkingSalary())},
                new String[]{"Total OT (Full Overtime Duties)", payroll.getTotalOt() + " OT (" + formatDecimal(payroll.getOvertimeDayMultiplier()) + "x day factor)"},
                new String[]{"OT Amount (Monthly Salary x Total OT / 30)", formatMoney(payroll.getOtAmount())},
                new String[]{"Total Payable Days (Working Days + OT)", formatDecimal(payroll.getTotalPayableDays()) + " day(s)"}
        );

        float rowY = 524f;
        for (int i = 0; i < rows.size(); i++) {
            if (i % 2 == 1) {
                stream.append("0.975 0.98 0.99 rg 37 ").append(rowY - 8).append(" 521 26 re f\n");
            }
            addText(stream, "F1", 9.5f, 0.15f, 0.20f, 0.28f, 48, rowY, rows.get(i)[0]);
            addText(stream, "F2", 9.5f, 0.05f, 0.08f, 0.14f, 415, rowY, rows.get(i)[1]);
            drawHorizontalLine(stream, 36, 559, rowY - 8, 0.91f, 0.93f, 0.96f);
            rowY -= 26f;
        }

        // Net Total Highlight Bar
        stream.append("0.99 0.95 0.85 rg 37 262 521 30 re f\n");
        addText(stream, "F2", 11, 0.039f, 0.098f, 0.184f, 48, 273, "TOTAL EARNED SALARY");
        addText(stream, "F2", 12, 0.039f, 0.098f, 0.184f, 415, 273, formatMoney(payroll.getTotalEarnedSalary()));

        // Payment Tracking Box
        drawOutlineRect(stream, 36, 174, 523, 72, 0.84f, 0.87f, 0.91f);
        addText(stream, "F2", 9, 0.039f, 0.098f, 0.184f, 48, 228, "PAYMENT RECORD DETAILS");
        addText(stream, "F1", 8.5f, 0.25f, 0.30f, 0.38f, 48, 208,
                "Payment Date: " + (payroll.getPaymentDate() != null ? payroll.getPaymentDate().format(DATE_FMT) : "Pending"));
        addText(stream, "F1", 8.5f, 0.25f, 0.30f, 0.38f, 225, 208,
                "Method: " + safeText(payroll.getPaymentMethod(), "Pending"));
        addText(stream, "F1", 8.5f, 0.25f, 0.30f, 0.38f, 365, 208,
                "Ref No: " + truncate(safeText(payroll.getPaymentReferenceNumber(), "N/A"), 24));
        addText(stream, "F1", 8, 0.42f, 0.47f, 0.55f, 48, 188,
                "Approval: " + (payroll.getApprovedByAdmin() != null
                        ? payroll.getApprovedByAdmin().getFullName() + " (" + payroll.getApprovedAt().toLocalDate().format(DATE_FMT) + ")"
                        : "Draft Preview"));

        // Signature Section
        drawHorizontalLine(stream, 48, 210, 108, 0.35f, 0.40f, 0.48f);
        addText(stream, "F2", 8.5f, 0.15f, 0.20f, 0.28f, 48, 93, "Employee Signature / Acknowledgement");

        drawHorizontalLine(stream, 355, 545, 108, 0.35f, 0.40f, 0.48f);
        addText(stream, "F2", 8.5f, 0.15f, 0.20f, 0.28f, 355, 93, "Authorized Signatory");
        addText(stream, "F1", 8, 0.35f, 0.40f, 0.48f, 355, 81, "BSS Suraksha Services Pvt. Ltd.");

        // Footer Note
        addText(stream, "F1", 7.5f, 0.48f, 0.52f, 0.58f, 36, 42,
                "System-generated salary slip for BSS Suraksha Services Pvt. Ltd. Confidential HR/Payroll Record.");

        return assemblePdfDocument(stream.toString(), logo);
    }

    private byte[] assemblePdfDocument(String contentStream, LogoImageData logo) {
        byte[] contentBytes = contentStream.getBytes(StandardCharsets.ISO_8859_1);
        List<byte[]> objects = new ArrayList<>();

        // Object 1: Catalog
        objects.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.ISO_8859_1));
        // Object 2: Pages
        objects.add("<< /Type /Pages /Kids [3 0 R] /Count 1 >>".getBytes(StandardCharsets.ISO_8859_1));

        String xObjectEntry = logo != null ? " /XObject << /ImLogo 6 0 R >>" : "";
        // Object 3: Page
        objects.add(("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + PAGE_WIDTH + " " + PAGE_HEIGHT + "]"
                + " /Resources << /Font << /F1 4 0 R /F2 5 0 R >>" + xObjectEntry + " >>"
                + " /Contents " + (logo != null ? "8 0 R" : "6 0 R") + " >>").getBytes(StandardCharsets.ISO_8859_1));

        // Object 4: Font F1 (Helvetica)
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.ISO_8859_1));
        // Object 5: Font F2 (Helvetica-Bold)
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.ISO_8859_1));

        if (logo != null) {
            // Object 6: Logo RGB Image with SMask 7
            byte[] imgHeader = ("<< /Type /XObject /Subtype /Image /Width " + logo.width + " /Height " + logo.height
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /SMask 7 0 R"
                    + " /Length " + logo.rgbCompressed.length + " >>\nstream\n").getBytes(StandardCharsets.ISO_8859_1);
            byte[] imgFooter = "\nendstream".getBytes(StandardCharsets.ISO_8859_1);
            objects.add(concat(imgHeader, logo.rgbCompressed, imgFooter));

            // Object 7: Logo Alpha SMask
            byte[] maskHeader = ("<< /Type /XObject /Subtype /Image /Width " + logo.width + " /Height " + logo.height
                    + " /ColorSpace /DeviceGray /BitsPerComponent 8 /Filter /FlateDecode"
                    + " /Length " + logo.alphaCompressed.length + " >>\nstream\n").getBytes(StandardCharsets.ISO_8859_1);
            byte[] maskFooter = "\nendstream".getBytes(StandardCharsets.ISO_8859_1);
            objects.add(concat(maskHeader, logo.alphaCompressed, maskFooter));
        }

        // Content Stream Object (Object 6 or 8)
        byte[] contentHeader = ("<< /Length " + contentBytes.length + " >>\nstream\n").getBytes(StandardCharsets.ISO_8859_1);
        byte[] contentFooter = "\nendstream".getBytes(StandardCharsets.ISO_8859_1);
        objects.add(concat(contentHeader, contentBytes, contentFooter));

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try {
            pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));
            pdf.write(new byte[]{(byte) '%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});

            List<Integer> offsets = new ArrayList<>();
            for (int i = 0; i < objects.size(); i++) {
                offsets.add(pdf.size());
                pdf.write(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.ISO_8859_1));
                pdf.write(objects.get(i));
                pdf.write("\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
            }

            int xrefStart = pdf.size();
            StringBuilder xref = new StringBuilder();
            xref.append("xref\n0 ").append(objects.size() + 1).append('\n');
            xref.append("0000000000 65535 f \n");
            for (int offset : offsets) {
                xref.append(String.format(Locale.US, "%010d 00000 n \n", offset));
            }
            xref.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
            xref.append("startxref\n").append(xrefStart).append("\n%%EOF");
            pdf.write(xref.toString().getBytes(StandardCharsets.ISO_8859_1));
            return pdf.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to build salary slip PDF", ex);
        }
    }

    private LogoImageData loadScaledLogo(int targetW, int targetH) {
        try {
            ClassPathResource resource = new ClassPathResource("assets/bss-logo.png");
            if (!resource.exists()) return null;
            BufferedImage source;
            try (InputStream is = resource.getInputStream()) {
                source = ImageIO.read(is);
            }
            if (source == null) return null;

            BufferedImage scaled = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = scaled.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.drawImage(source, 0, 0, targetW, targetH, null);
            g2d.dispose();

            byte[] rgb = new byte[targetW * targetH * 3];
            byte[] alpha = new byte[targetW * targetH];
            int rgbIdx = 0;
            int alphaIdx = 0;

            for (int y = 0; y < targetH; y++) {
                for (int x = 0; x < targetW; x++) {
                    int argb = scaled.getRGB(x, y);
                    alpha[alphaIdx++] = (byte) ((argb >>> 24) & 0xFF);
                    rgb[rgbIdx++] = (byte) ((argb >>> 16) & 0xFF);
                    rgb[rgbIdx++] = (byte) ((argb >>> 8) & 0xFF);
                    rgb[rgbIdx++] = (byte) (argb & 0xFF);
                }
            }
            return new LogoImageData(targetW, targetH, deflate(rgb), deflate(alpha));
        } catch (Exception ex) {
            return null;
        }
    }

    private byte[] deflate(byte[] raw) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        while (!deflater.finished()) {
            int count = deflater.deflate(buf);
            out.write(buf, 0, count);
        }
        deflater.end();
        return out.toByteArray();
    }

    private byte[] concat(byte[] a, byte[] b, byte[] c) {
        byte[] res = new byte[a.length + b.length + c.length];
        System.arraycopy(a, 0, res, 0, a.length);
        System.arraycopy(b, 0, res, a.length, b.length);
        System.arraycopy(c, 0, res, a.length + b.length, c.length);
        return res;
    }

    private void addText(StringBuilder sb, String font, float size,
                         float r, float g, float b, float x, float y, String text) {
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg\n", r, g, b));
        sb.append("BT /").append(font).append(' ').append(size).append(" Tf ")
                .append(x).append(' ').append(y).append(" Td (")
                .append(escapePdfString(text)).append(") Tj ET\n");
    }

    private void drawOutlineRect(StringBuilder sb, float x, float y, float w, float h,
                                 float r, float g, float b) {
        sb.append(String.format(Locale.US, "0.8 w %.3f %.3f %.3f RG %.2f %.2f %.2f %.2f re S\n", r, g, b, x, y, w, h));
    }

    private void drawHorizontalLine(StringBuilder sb, float x1, float x2, float y,
                                    float r, float g, float b) {
        sb.append(String.format(Locale.US, "0.6 w %.3f %.3f %.3f RG %.2f %.2f m %.2f %.2f l S\n", r, g, b, x1, y, x2, y));
    }

    private String escapePdfString(String input) {
        if (input == null) return "";
        String asciiSafe = input.replace('₹', ' ')
                .replaceAll("[^\\x20-\\x7E]", " ");
        return asciiSafe
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private String formatMoney(BigDecimal val) {
        BigDecimal safe = val != null ? val : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ENGLISH);
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return "Rs. " + df.format(safe);
    }

    private String formatDecimal(BigDecimal val) {
        return val != null ? val.stripTrailingZeros().toPlainString() : "0";
    }

    private String safeText(String val) {
        return val != null && !val.isBlank() ? val : "N/A";
    }

    private String safeText(String val, String fallback) {
        return val != null && !val.isBlank() ? val : fallback;
    }

    private String truncate(String val, int max) {
        if (val == null || val.length() <= max) return val;
        return val.substring(0, Math.max(0, max - 3)) + "...";
    }

    private record LogoImageData(int width, int height, byte[] rgbCompressed, byte[] alphaCompressed) {
    }
}
