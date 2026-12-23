package com.bss.security.dto.request;

import jakarta.validation.constraints.NotNull;

public class UpdateSupervisorStatusRequest {

    @NotNull(message = "Account enabled status is required")
    private Boolean enabled;

    public UpdateSupervisorStatusRequest() {
    }

    public UpdateSupervisorStatusRequest(Boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
