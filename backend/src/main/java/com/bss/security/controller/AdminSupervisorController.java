package com.bss.security.controller;

import com.bss.security.dto.request.CreateSupervisorRequest;
import com.bss.security.dto.request.UpdateSupervisorRequest;
import com.bss.security.dto.request.UpdateSupervisorStatusRequest;
import com.bss.security.dto.response.SupervisorResponse;
import com.bss.security.service.SupervisorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/supervisors")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSupervisorController {

    private final SupervisorService supervisorService;

    public AdminSupervisorController(SupervisorService supervisorService) {
        this.supervisorService = supervisorService;
    }

    @GetMapping
    public ResponseEntity<List<SupervisorResponse>> getAllSupervisors(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean enabled) {
        return ResponseEntity.ok(supervisorService.getAllSupervisors(search, enabled));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SupervisorResponse> getSupervisorById(@PathVariable Long id) {
        return ResponseEntity.ok(supervisorService.getSupervisorById(id));
    }

    @PostMapping
    public ResponseEntity<SupervisorResponse> createSupervisor(
            @Valid @RequestBody CreateSupervisorRequest request) {
        SupervisorResponse created = supervisorService.createSupervisor(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SupervisorResponse> updateSupervisor(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSupervisorRequest request) {
        return ResponseEntity.ok(supervisorService.updateSupervisor(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<SupervisorResponse> updateSupervisorStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSupervisorStatusRequest request) {
        return ResponseEntity.ok(supervisorService.updateSupervisorStatus(id, request.getEnabled()));
    }
}
