package com.bss.security.service;

import com.bss.security.dto.request.CreateSupervisorRequest;
import com.bss.security.dto.request.UpdateSupervisorRequest;
import com.bss.security.dto.response.SupervisorResponse;
import com.bss.security.entity.Role;
import com.bss.security.entity.SecurityGuard;
import com.bss.security.entity.User;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.exception.ResourceNotFoundException;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SupervisorService {

    private final UserRepository userRepository;
    private final SecurityGuardRepository securityGuardRepository;
    private final PasswordEncoder passwordEncoder;

    public SupervisorService(UserRepository userRepository,
                             SecurityGuardRepository securityGuardRepository,
                             PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.securityGuardRepository = securityGuardRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<SupervisorResponse> getAllSupervisors(String search, Boolean enabled) {
        List<User> supervisors = userRepository.findByRoleOrderByCreatedAtDesc(Role.SUPERVISOR);
        List<SecurityGuard> allGuards = securityGuardRepository.findAllWithSupervisorOrderByCreatedAtDesc();

        Map<Long, List<SecurityGuard>> guardsBySupervisor = allGuards.stream()
                .filter(g -> g.getSupervisor() != null)
                .collect(Collectors.groupingBy(g -> g.getSupervisor().getId()));

        String normalizedSearch = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;

        return supervisors.stream()
                .filter(u -> enabled == null || u.isEnabled() == enabled)
                .filter(u -> normalizedSearch == null
                        || (u.getFullName() != null && u.getFullName().toLowerCase().contains(normalizedSearch))
                        || (u.getEmail() != null && u.getEmail().toLowerCase().contains(normalizedSearch))
                        || (u.getPhone() != null && u.getPhone().toLowerCase().contains(normalizedSearch)))
                .map(u -> toResponse(u, guardsBySupervisor.getOrDefault(u.getId(), List.of())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SupervisorResponse getSupervisorById(Long id) {
        User supervisor = findSupervisorEntityById(id);
        long totalGuards = securityGuardRepository.countBySupervisorId(id);
        long activeGuards = securityGuardRepository.countBySupervisorIdAndActiveTrue(id);
        return SupervisorResponse.fromEntity(supervisor, totalGuards, activeGuards);
    }

    @Transactional
    public SupervisorResponse createSupervisor(CreateSupervisorRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email " + normalizedEmail + " already exists");
        }

        User supervisor = new User(
                request.getFullName().trim(),
                normalizedEmail,
                request.getPhone().trim(),
                passwordEncoder.encode(request.getPassword()),
                Role.SUPERVISOR
        );

        User saved = userRepository.save(supervisor);
        return SupervisorResponse.fromEntity(saved, 0L, 0L);
    }

    @Transactional
    public SupervisorResponse updateSupervisor(Long id, UpdateSupervisorRequest request) {
        User supervisor = findSupervisorEntityById(id);
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (!supervisor.getEmail().equalsIgnoreCase(normalizedEmail) && userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email " + normalizedEmail + " already exists");
        }

        supervisor.setFullName(request.getFullName().trim());
        supervisor.setEmail(normalizedEmail);
        supervisor.setPhone(request.getPhone().trim());

        if (StringUtils.hasText(request.getPassword())) {
            if (request.getPassword().length() < 6) {
                throw new BadRequestException("Password must be at least 6 characters");
            }
            supervisor.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        if (request.getEnabled() != null) {
            supervisor.setEnabled(request.getEnabled());
        }

        User updated = userRepository.save(supervisor);
        long totalGuards = securityGuardRepository.countBySupervisorId(id);
        long activeGuards = securityGuardRepository.countBySupervisorIdAndActiveTrue(id);
        return SupervisorResponse.fromEntity(updated, totalGuards, activeGuards);
    }

    @Transactional
    public SupervisorResponse updateSupervisorStatus(Long id, boolean enabled) {
        User supervisor = findSupervisorEntityById(id);
        supervisor.setEnabled(enabled);
        User updated = userRepository.save(supervisor);

        long totalGuards = securityGuardRepository.countBySupervisorId(id);
        long activeGuards = securityGuardRepository.countBySupervisorIdAndActiveTrue(id);
        return SupervisorResponse.fromEntity(updated, totalGuards, activeGuards);
    }

    private User findSupervisorEntityById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supervisor not found with id: " + id));
        if (user.getRole() != Role.SUPERVISOR) {
            throw new ResourceNotFoundException("Supervisor not found with id: " + id);
        }
        return user;
    }

    private SupervisorResponse toResponse(User supervisor, List<SecurityGuard> guards) {
        long total = guards.size();
        long active = guards.stream().filter(SecurityGuard::isActive).count();
        return SupervisorResponse.fromEntity(supervisor, total, active);
    }
}
