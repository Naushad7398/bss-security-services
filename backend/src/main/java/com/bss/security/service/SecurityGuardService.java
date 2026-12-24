package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.CreateGuardRequest;
import com.bss.security.dto.request.OnboardEmployeeRequest;
import com.bss.security.dto.request.UpdateGuardRequest;
import com.bss.security.dto.response.ApplicationResponse;
import com.bss.security.dto.response.OnboardingPrefillResponse;
import com.bss.security.dto.response.SecurityGuardResponse;
import com.bss.security.entity.*;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.ApplicationRepository;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SecurityGuardService {

    private final SecurityGuardRepository guardRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final FileStorageService fileStorageService;
    private final Clock clock;

    public SecurityGuardService(SecurityGuardRepository guardRepository,
                                UserRepository userRepository,
                                ApplicationRepository applicationRepository,
                                FileStorageService fileStorageService,
                                Clock attendanceClock) {
        this.guardRepository = guardRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.fileStorageService = fileStorageService;
        this.clock = attendanceClock;
    }

    @Transactional(readOnly = true)
    public List<SecurityGuardResponse> getGuardsForAdmin(String search, Long supervisorId, String site, Boolean active) {
        List<SecurityGuard> guards = guardRepository.findAllWithSupervisorOrderByCreatedAtDesc();
        return filterAndMapGuards(guards, search, supervisorId, site, active, true);
    }

    @Transactional(readOnly = true)
    public List<SecurityGuardResponse> getGuardsForSupervisor(Long supervisorId, String search, String site, Boolean active) {
        List<SecurityGuard> guards = guardRepository.findBySupervisorIdWithSupervisor(supervisorId);
        return filterAndMapGuards(guards, search, null, site, active, false);
    }

    @Transactional(readOnly = true)
    public SecurityGuardResponse getGuardById(Long id) {
        SecurityGuard guard = findGuardEntity(id);
        return SecurityGuardResponse.fromEntity(guard);
    }

    @Transactional
    public SecurityGuardResponse createGuard(CreateGuardRequest request) {
        String employeeId = request.getEmployeeId().trim();
        if (guardRepository.existsByEmployeeIdIgnoreCase(employeeId)) {
            throw new DuplicateResourceException("A security guard with Employee ID '" + employeeId + "' already exists");
        }

        User supervisor = resolveSupervisor(request.getSupervisorId());
        boolean isActive = request.getActive() == null || request.getActive();

        SecurityGuard guard = new SecurityGuard(
                employeeId,
                request.getFullName().trim(),
                request.getPhone().trim(),
                request.getDeploymentSite().trim(),
                supervisor,
                request.getJoiningDate(),
                isActive
        );
        if (StringUtils.hasText(request.getDesignation())) {
            guard.setDesignation(request.getDesignation().trim());
        }

        SecurityGuard saved = guardRepository.save(guard);
        return SecurityGuardResponse.fromEntity(saved);
    }

    @Transactional
    public SecurityGuardResponse updateGuard(Long id, UpdateGuardRequest request) {
        SecurityGuard guard = findGuardEntity(id);
        String employeeId = request.getEmployeeId().trim();

        if (guardRepository.existsByEmployeeIdIgnoreCaseAndIdNot(employeeId, id)) {
            throw new DuplicateResourceException("A security guard with Employee ID '" + employeeId + "' already exists");
        }

        User supervisor = resolveSupervisor(request.getSupervisorId());

        guard.setEmployeeId(employeeId);
        guard.setFullName(request.getFullName().trim());
        guard.setPhone(request.getPhone().trim());
        guard.setDeploymentSite(request.getDeploymentSite().trim());
        if (StringUtils.hasText(request.getDesignation())) {
            guard.setDesignation(request.getDesignation().trim());
        } else {
            guard.setDesignation(null);
        }
        guard.setJoiningDate(request.getJoiningDate());
        guard.setSupervisor(supervisor);
        if (request.getActive() != null) {
            guard.setActive(request.getActive());
        }

        SecurityGuard updated = guardRepository.save(guard);
        return SecurityGuardResponse.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public OnboardingPrefillResponse getOnboardingPrefill(Long applicationId) {
        Application application = validateEligibleForOnboarding(applicationId);

        OnboardingPrefillResponse prefill = new OnboardingPrefillResponse();
        prefill.setApplicationId(application.getId());
        prefill.setSuggestedEmployeeId(generateUniqueEmployeeId());
        prefill.setFullName(application.getFullName());
        prefill.setPhone(application.getPhone());
        prefill.setAddress(application.getAddress());
        prefill.setHeight(ApplicationResponse.formatHeight(application.getHeightFeet(), application.getHeightInches()));
        boolean hasPhoto = StringUtils.hasText(application.getPhotoPath());
        prefill.setHasPhoto(hasPhoto);
        prefill.setPhotoUrl(hasPhoto ? "/api/applications/" + application.getId() + "/photo" : null);
        prefill.setSuggestedDesignation(application.getJob() != null ? application.getJob().getTitle() : "Security Guard");
        prefill.setSuggestedJoiningDate(LocalDate.now(clock.withZone(TimeConfig.IST_ZONE)));
        return prefill;
    }

    @Transactional
    public SecurityGuardResponse createEmployeeFromApplication(Long applicationId, OnboardEmployeeRequest request) {
        Application application = validateEligibleForOnboarding(applicationId);

        String employeeId = StringUtils.hasText(request.getEmployeeId())
                ? request.getEmployeeId().trim()
                : generateUniqueEmployeeId();

        if (guardRepository.existsByEmployeeIdIgnoreCase(employeeId)) {
            throw new DuplicateResourceException("A security guard with Employee ID '" + employeeId + "' already exists");
        }

        User supervisor = resolveSupervisor(request.getSupervisorId());
        boolean isActive = request.getActive() == null || request.getActive();

        SecurityGuard guard = new SecurityGuard();
        guard.setEmployeeId(employeeId);
        guard.setFullName(application.getFullName());
        guard.setPhone(application.getPhone());
        guard.setAddress(application.getAddress());
        guard.setHeight(ApplicationResponse.formatHeight(application.getHeightFeet(), application.getHeightInches()));
        guard.setPhotoPath(application.getPhotoPath());
        guard.setSourceApplication(application);
        guard.setDesignation(request.getDesignation().trim());
        guard.setDeploymentSite(request.getDeploymentSite().trim());
        guard.setJoiningDate(request.getJoiningDate());
        guard.setSupervisor(supervisor);
        guard.setActive(isActive);

        SecurityGuard saved = guardRepository.saveAndFlush(guard);
        return SecurityGuardResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public Resource getGuardPhotoForAdmin(Long guardId) {
        SecurityGuard guard = findGuardEntity(guardId);
        if (!StringUtils.hasText(guard.getPhotoPath())) {
            throw new ResourceNotFoundException("Photograph not available for security guard id: " + guardId);
        }
        return fileStorageService.loadCandidatePhoto(guard.getPhotoPath());
    }

    @Transactional(readOnly = true)
    public String getGuardPhotoMimeType(Long guardId) {
        SecurityGuard guard = findGuardEntity(guardId);
        return fileStorageService.detectPhotoMimeType(guard.getPhotoPath());
    }

    private Application validateEligibleForOnboarding(Long applicationId) {
        Application application = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new BadRequestException("Cannot create employee: application must be APPROVED first");
        }
        if (application.getDocumentVerificationStatus() != DocumentVerificationStatus.VERIFIED) {
            throw new BadRequestException("Cannot create employee before documents are verified");
        }
        if (guardRepository.existsBySourceApplicationId(applicationId) || application.getOnboardedGuard() != null) {
            throw new DuplicateResourceException("An employee record has already been created from application #" + applicationId);
        }
        return application;
    }

    private String generateUniqueEmployeeId() {
        long seq = guardRepository.count() + 1001L;
        String candidate = "BSS-G-" + seq;
        while (guardRepository.existsByEmployeeIdIgnoreCase(candidate)) {
            seq++;
            candidate = "BSS-G-" + seq;
        }
        return candidate;
    }

    @Transactional
    public SecurityGuardResponse assignSupervisor(Long guardId, Long supervisorId) {
        SecurityGuard guard = findGuardEntity(guardId);
        User supervisor = resolveSupervisor(supervisorId);
        guard.setSupervisor(supervisor);
        SecurityGuard updated = guardRepository.save(guard);
        return SecurityGuardResponse.fromEntity(updated);
    }

    @Transactional
    public SecurityGuardResponse updateGuardStatus(Long guardId, boolean active) {
        SecurityGuard guard = findGuardEntity(guardId);
        guard.setActive(active);
        SecurityGuard updated = guardRepository.save(guard);
        return SecurityGuardResponse.fromEntity(updated);
    }

    private SecurityGuard findGuardEntity(Long id) {
        return guardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Security guard not found with id: " + id));
    }

    private User resolveSupervisor(Long supervisorId) {
        if (supervisorId == null) {
            return null;
        }
        User supervisor = userRepository.findById(supervisorId)
                .orElseThrow(() -> new ResourceNotFoundException("Supervisor not found with id: " + supervisorId));
        if (supervisor.getRole() != Role.SUPERVISOR) {
            throw new BadRequestException("Selected user (id: " + supervisorId + ") does not have the SUPERVISOR role");
        }
        if (!supervisor.isEnabled()) {
            throw new BadRequestException("Cannot assign guard to a disabled supervisor account");
        }
        return supervisor;
    }

    public static boolean matchesFilters(
            SecurityGuard g, String search, Long supervisorId, String site) {
        if (supervisorId != null) {
            if (supervisorId == 0L) {
                if (g.getSupervisor() != null) {
                    return false;
                }
            } else if (g.getSupervisor() == null || !g.getSupervisor().getId().equals(supervisorId)) {
                return false;
            }
        }

        if (StringUtils.hasText(site)) {
            String normalizedSite = site.trim().toLowerCase();
            if (g.getDeploymentSite() == null || !g.getDeploymentSite().toLowerCase().contains(normalizedSite)) {
                return false;
            }
        }

        if (StringUtils.hasText(search)) {
            String q = search.trim().toLowerCase();
            boolean matchesSearch = (g.getFullName() != null && g.getFullName().toLowerCase().contains(q))
                    || (g.getEmployeeId() != null && g.getEmployeeId().toLowerCase().contains(q))
                    || (g.getPhone() != null && g.getPhone().toLowerCase().contains(q))
                    || (g.getDeploymentSite() != null && g.getDeploymentSite().toLowerCase().contains(q))
                    || (g.getSupervisor() != null && g.getSupervisor().getFullName() != null
                        && g.getSupervisor().getFullName().toLowerCase().contains(q));
            if (!matchesSearch) {
                return false;
            }
        }
        return true;
    }

    private List<SecurityGuardResponse> filterAndMapGuards(
            List<SecurityGuard> guards, String search, Long supervisorId, String site, Boolean active, boolean includeOnboardingDetails) {
        return guards.stream()
                .filter(g -> active == null || g.isActive() == active)
                .filter(g -> matchesFilters(g, search, supervisorId, site))
                .map(g -> SecurityGuardResponse.fromEntity(g, includeOnboardingDetails))
                .collect(Collectors.toList());
    }
}
