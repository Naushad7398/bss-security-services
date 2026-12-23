package com.bss.security.service;

import com.bss.security.config.TimeConfig;
import com.bss.security.dto.request.CreateGuardRequest;
import com.bss.security.dto.request.CreateSupervisorRequest;
import com.bss.security.dto.request.LoginRequest;
import com.bss.security.dto.request.RegisterRequest;
import com.bss.security.dto.response.AuthResponse;
import com.bss.security.dto.response.SecurityGuardResponse;
import com.bss.security.dto.response.SupervisorResponse;
import com.bss.security.dto.response.UserResponse;
import com.bss.security.entity.LoginActivity;
import com.bss.security.entity.Role;
import com.bss.security.entity.SecurityGuard;
import com.bss.security.entity.User;
import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.DuplicateResourceException;
import com.bss.security.repository.ApplicationRepository;
import com.bss.security.repository.LoginActivityRepository;
import com.bss.security.repository.SecurityGuardRepository;
import com.bss.security.repository.UserRepository;
import com.bss.security.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthAndSupervisorServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private LoginActivityRepository loginActivityRepository;

    @Mock
    private SecurityGuardRepository guardRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private FileStorageService fileStorageService;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider tokenProvider;
    private AuthService authService;
    private SupervisorService supervisorService;
    private SecurityGuardService guardService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        tokenProvider = new JwtTokenProvider(
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970",
                86400000L
        );
        authService = new AuthService(userRepository, loginActivityRepository, passwordEncoder, tokenProvider);
        supervisorService = new SupervisorService(userRepository, guardRepository, passwordEncoder);
        guardService = new SecurityGuardService(
                guardRepository, userRepository, applicationRepository, fileStorageService, Clock.system(TimeConfig.IST_ZONE));
    }

    @Test
    void publicRegistrationAlwaysAssignsApplicantRole() {
        RegisterRequest req = new RegisterRequest("Applicant One", "APP@example.com", "9876543210", "secret123");

        when(userRepository.existsByEmail("app@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserResponse created = authService.register(req);

        assertThat(created.getRole()).isEqualTo(Role.APPLICANT);
        assertThat(created.getEmail()).isEqualTo("app@example.com");
    }

    @Test
    void supervisorCreationAndBcryptJwtAuthenticationWorkEndToEnd() {
        CreateSupervisorRequest createReq = new CreateSupervisorRequest();
        createReq.setFullName("Vikram Rathore");
        createReq.setEmail("Vikram@bsssuraksha.com");
        createReq.setPhone("9811122233");
        createReq.setPassword("SupPass@123");

        when(userRepository.existsByEmail("vikram@bsssuraksha.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });

        SupervisorResponse supResponse = supervisorService.createSupervisor(createReq);
        assertThat(supResponse.getRole()).isEqualTo(Role.SUPERVISOR);
        assertThat(supResponse.isEnabled()).isTrue();

        User persistedSup = new User(
                "Vikram Rathore",
                "vikram@bsssuraksha.com",
                "9811122233",
                passwordEncoder.encode("SupPass@123"),
                Role.SUPERVISOR
        );
        persistedSup.setId(42L);

        when(userRepository.findByEmail("vikram@bsssuraksha.com")).thenReturn(Optional.of(persistedSup));
        when(loginActivityRepository.save(any(LoginActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse loginResp = authService.login(
                new LoginRequest("vikram@bsssuraksha.com", "SupPass@123"),
                "JUnit",
                "127.0.0.1"
        );

        assertThat(loginResp.getRole()).isEqualTo(Role.SUPERVISOR);
        assertThat(tokenProvider.validateToken(loginResp.getToken())).isTrue();
        assertThat(tokenProvider.getUserIdFromJWT(loginResp.getToken())).isEqualTo(42L);
    }

    @Test
    void disabledSupervisorCannotLogin() {
        User disabledSup = new User(
                "Disabled Sup", "disabled@bss.com", "9811122234",
                passwordEncoder.encode("SupPass@123"), Role.SUPERVISOR);
        disabledSup.setId(43L);
        disabledSup.setEnabled(false);

        when(userRepository.findByEmail("disabled@bss.com")).thenReturn(Optional.of(disabledSup));

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("disabled@bss.com", "SupPass@123"), "JUnit", "127.0.0.1"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void guardCreationRejectsDuplicateEmployeeIdAndNonSupervisorAssignment() {
        CreateGuardRequest dupReq = new CreateGuardRequest();
        dupReq.setEmployeeId("BSS-G-101");
        dupReq.setFullName("Guard One");
        dupReq.setPhone("9988776655");
        dupReq.setDeploymentSite("Sector 62");
        dupReq.setJoiningDate(LocalDate.of(2026, 1, 1));

        when(guardRepository.existsByEmployeeIdIgnoreCase("BSS-G-101")).thenReturn(true);

        assertThatThrownBy(() -> guardService.createGuard(dupReq))
                .isInstanceOf(DuplicateResourceException.class);

        CreateGuardRequest badSupReq = new CreateGuardRequest();
        badSupReq.setEmployeeId("BSS-G-102");
        badSupReq.setFullName("Guard Two");
        badSupReq.setPhone("9988776656");
        badSupReq.setDeploymentSite("Sector 62");
        badSupReq.setJoiningDate(LocalDate.of(2026, 1, 1));
        badSupReq.setSupervisorId(99L);

        User applicantUser = new User("Not Sup", "app@bss.com", "9999999999", "hash", Role.APPLICANT);
        applicantUser.setId(99L);

        when(guardRepository.existsByEmployeeIdIgnoreCase("BSS-G-102")).thenReturn(false);
        when(userRepository.findById(99L)).thenReturn(Optional.of(applicantUser));

        assertThatThrownBy(() -> guardService.createGuard(badSupReq))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("SUPERVISOR role");
    }

    @Test
    void guardSearchAndFiltersWorkByNameEmployeeIdSupervisorAndSite() {
        User sup1 = new User("Sup One", "s1@bss.com", "9000000010", "h", Role.SUPERVISOR);
        sup1.setId(10L);
        User sup2 = new User("Sup Two", "s2@bss.com", "9000000011", "h", Role.SUPERVISOR);
        sup2.setId(20L);

        SecurityGuard g1 = new SecurityGuard("BSS-G-01", "Arjun Verma", "9000000001", "Noida Plant", sup1, LocalDate.now(), true);
        g1.setId(1L);
        SecurityGuard g2 = new SecurityGuard("BSS-G-02", "Karan Singh", "9000000002", "Gorakhpur Hub", sup2, LocalDate.now(), true);
        g2.setId(2L);

        when(guardRepository.findAllWithSupervisorOrderByCreatedAtDesc()).thenReturn(List.of(g1, g2));

        List<SecurityGuardResponse> byEmp = guardService.getGuardsForAdmin("BSS-G-02", null, null, null);
        assertThat(byEmp).hasSize(1);
        assertThat(byEmp.get(0).getFullName()).isEqualTo("Karan Singh");

        List<SecurityGuardResponse> bySupAndSite = guardService.getGuardsForAdmin("Arjun", 10L, "Noida", true);
        assertThat(bySupAndSite).hasSize(1);
        assertThat(bySupAndSite.get(0).getEmployeeId()).isEqualTo("BSS-G-01");
    }
}
