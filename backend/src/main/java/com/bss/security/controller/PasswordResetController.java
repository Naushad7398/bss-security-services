package com.bss.security.controller;

import com.bss.security.dto.request.ForgotPasswordRequest;
import com.bss.security.dto.request.ResetPasswordRequest;
import com.bss.security.dto.request.VerifyOtpRequest;
import com.bss.security.dto.response.PasswordResetMessageResponse;
import com.bss.security.dto.response.VerifyOtpResponse;
import com.bss.security.service.ForgotPasswordService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class PasswordResetController {

    private final ForgotPasswordService forgotPasswordService;

    public PasswordResetController(ForgotPasswordService forgotPasswordService) {
        this.forgotPasswordService = forgotPasswordService;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<PasswordResetMessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(
                forgotPasswordService.requestPasswordResetOtp(request.getEmail(), getClientIp(httpRequest)));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<VerifyOtpResponse> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(
                forgotPasswordService.verifyOtp(request.getEmail(), request.getOtp(), getClientIp(httpRequest)));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<PasswordResetMessageResponse> resendOtp(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(
                forgotPasswordService.resendOtp(request.getEmail(), getClientIp(httpRequest)));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<PasswordResetMessageResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(
                forgotPasswordService.resetPassword(request, getClientIp(httpRequest)));
    }

    private String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null || xfHeader.isBlank()) {
            String remoteAddr = request.getRemoteAddr();
            return remoteAddr != null ? remoteAddr : "unknown";
        }
        return xfHeader.split(",")[0].trim();
    }
}
