package com.bss.security.dto.request;

import jakarta.validation.constraints.NotNull;

public class UpdateGuardStatusRequest {

    @NotNull(message = "Active status is required")
    private Boolean active;

    public UpdateGuardStatusRequest() {
    }

    public UpdateGuardStatusRequest(Boolean active) {
        this.active = active;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
