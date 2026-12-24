package com.bss.security.dto.response;

public class PasswordResetMessageResponse {

    private String message;

    public PasswordResetMessageResponse() {
    }

    public PasswordResetMessageResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
