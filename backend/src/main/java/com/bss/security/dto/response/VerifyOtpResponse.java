package com.bss.security.dto.response;

public class VerifyOtpResponse {

    private boolean verified;
    private String resetToken;
    private long expiresInSeconds;
    private String message;

    public VerifyOtpResponse() {
    }

    public VerifyOtpResponse(boolean verified, String resetToken, long expiresInSeconds, String message) {
        this.verified = verified;
        this.resetToken = resetToken;
        this.expiresInSeconds = expiresInSeconds;
        this.message = message;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public String getResetToken() {
        return resetToken;
    }

    public void setResetToken(String resetToken) {
        this.resetToken = resetToken;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public void setExpiresInSeconds(long expiresInSeconds) {
        this.expiresInSeconds = expiresInSeconds;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
