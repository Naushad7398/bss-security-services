package com.bss.security.dto.request;

import jakarta.validation.constraints.Size;

public class ApprovePayrollRequest {

    private boolean acknowledgeIncompleteAttendance = false;

    @Size(max = 500, message = "Review notes must not exceed 500 characters")
    private String reviewNotes;

    public boolean isAcknowledgeIncompleteAttendance() {
        return acknowledgeIncompleteAttendance;
    }

    public void setAcknowledgeIncompleteAttendance(boolean acknowledgeIncompleteAttendance) {
        this.acknowledgeIncompleteAttendance = acknowledgeIncompleteAttendance;
    }

    public String getReviewNotes() {
        return reviewNotes;
    }

    public void setReviewNotes(String reviewNotes) {
        this.reviewNotes = reviewNotes;
    }
}
