package com.bss.security.dto.request;

import jakarta.validation.constraints.Size;

public class FutureContactNoteRequest {

    @Size(max = 1000, message = "Contact notes must not exceed 1000 characters")
    private String notes;

    public FutureContactNoteRequest() {
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
