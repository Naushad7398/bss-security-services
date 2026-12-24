package com.bss.security.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RequestReuploadRequest {

    @NotBlank(message = "Re-upload reason is required")
    @Size(min = 3, max = 1000, message = "Re-upload reason must be between 3 and 1000 characters")
    private String reason;

    /**
     * Target document: "ALL", "IDENTITY_DOCUMENT", or "TENTH_MARKSHEET".
     */
    private String documentType = "ALL";

    public RequestReuploadRequest() {
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }
}
