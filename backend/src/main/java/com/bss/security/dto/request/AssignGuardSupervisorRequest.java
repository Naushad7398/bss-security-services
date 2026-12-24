package com.bss.security.dto.request;

public class AssignGuardSupervisorRequest {

    private Long supervisorId;

    public AssignGuardSupervisorRequest() {
    }

    public AssignGuardSupervisorRequest(Long supervisorId) {
        this.supervisorId = supervisorId;
    }

    public Long getSupervisorId() {
        return supervisorId;
    }

    public void setSupervisorId(Long supervisorId) {
        this.supervisorId = supervisorId;
    }
}
