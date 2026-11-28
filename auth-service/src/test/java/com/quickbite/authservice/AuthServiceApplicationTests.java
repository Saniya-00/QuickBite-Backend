package com.quickbite.authservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.quickbite.authservice.dto.*;
import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.DuplicateEmailException;
import com.quickbite.authservice.exception.ForbiddenOperationException;
import com.quickbite.authservice.exception.InvalidCredentialsException;
import com.quickbite.authservice.exception.InvalidRegistrationRoleException;
import com.quickbite.authservice.repository.UserRepository;
import com.quickbite.authservice.security.JwtUtil;
import com.quickbite.authservice.service.AuthService;
import com.quickbite.authservice.service.CaptchaService;

@ExtendWith(MockitoExtension.class)
class AuthServiceApplicationTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private CaptchaService captchaService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("TEST@gmail.com");
        registerRequest.setPassword("Test@123");
        registerRequest.setCaptchaId("cap-1");
        registerRequest.setCaptchaAnswer("ABCDE");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("TEST@gmail.com");
        loginRequest.setPassword("Test@123");
        loginRequest.setCaptchaId("cap-1");
        loginRequest.setCaptchaAnswer("ABCDE");
    }

    @Test
    void registerSuccessfully() {
        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Test@123"))
                .thenReturn("hashedPassword");

        User savedUser = new User("test@gmail.com", "hashedPassword", Role.CUSTOMER);
        savedUser.setUserId(1L);

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        when(jwtUtil.generateToken(any(User.class)))
                .thenReturn("test-jwt-token");

        UserResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        assertEquals("test@gmail.com", response.getEmail());
        assertEquals(Role.CUSTOMER, response.getRole());
        assertEquals(ApprovalStatus.APPROVED, response.getApprovalStatus());
        assertEquals("test-jwt-token", response.getToken());

        verify(captchaService).verifyCaptcha("cap-1", "ABCDE");
        verify(passwordEncoder).encode("Test@123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerAdminIsRejected() {
        registerRequest.setRole(Role.ADMIN);
        assertThrows(ForbiddenOperationException.class,
                () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerPartnerRemainsPendingWithoutToken() {
        registerRequest.setRole(Role.RESTAURANT);
        when(userRepository.existsByEmail("test@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("Test@123")).thenReturn("hashedPassword");
        User savedUser = new User("test@gmail.com", "hashedPassword", Role.RESTAURANT);
        savedUser.setUserId(2L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponse response = authService.register(registerRequest);
        assertEquals(ApprovalStatus.PENDING, response.getApprovalStatus());
        assertNull(response.getToken());
    }

    @Test
    void registerWithDuplicateEmail() {
        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(true);

        assertThrows(DuplicateEmailException.class,
                () -> authService.register(registerRequest));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registrationCannotAssignAdminRole() {
        registerRequest.setRole(Role.ADMIN);

        assertThrows(InvalidRegistrationRoleException.class, () -> authService.register(registerRequest));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginSuccessfully() {
        User user = new User("test@gmail.com", "hashedPassword", Role.CUSTOMER);

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test@123", "hashedPassword"))
                .thenReturn(true);

        when(jwtUtil.generateToken(any(User.class)))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals("test-jwt-token", response.getToken());
        assertEquals(Role.CUSTOMER, response.getRole());

        verify(captchaService).verifyCaptcha("cap-1", "ABCDE");
        verify(jwtUtil).generateToken(user);
    }

    @Test
    void loginPendingPartnerIsRejected() {
        User user = new User("test@gmail.com", "hashedPassword", Role.DELIVERY_PARTNER);
        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Test@123", "hashedPassword")).thenReturn(true);

        assertThrows(ForbiddenOperationException.class, () -> authService.login(loginRequest));
    }

    @Test
    void loginWithIncorrectPassword() {
        User user = new User("test@gmail.com", "hashedPassword", Role.CUSTOMER);

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test@123", "hashedPassword"))
                .thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));

        verify(jwtUtil, never()).generateToken(any(User.class));
    }

    @Test
    void loginWithUnregisteredEmail() {
        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtUtil, never()).generateToken(any(User.class));
    }

    @Test
    void loginInactiveAccountIsRejected() {
        User user = new User("test@gmail.com", "hashedPassword", Role.RESTAURANT);
        user.setApprovalStatus(ApprovalStatus.APPROVED);
        user.setActive(false);

        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Test@123", "hashedPassword")).thenReturn(true);

        assertThrows(ForbiddenOperationException.class, () -> authService.login(loginRequest));
        verify(jwtUtil, never()).generateToken(any(User.class));
    }

    @Test
    void adminCanCreateApprovedDeliveryRiderAccount() {
        CreateDeliveryRiderRequest req = new CreateDeliveryRiderRequest();
        req.setFullName("Priya Nair");
        req.setEmail("Priya.Rider@QuickBite.io");
        req.setPassword("Rider@123");
        req.setPhone("+919880112233");
        req.setVehicleInfo("Ather 450X - KA-03-QB-712");
        req.setServiceZone("MG Road");

        when(userRepository.existsByEmail("priya.rider@quickbite.io")).thenReturn(false);
        when(passwordEncoder.encode("Rider@123")).thenReturn("encoded-pw");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId(25L);
            return u;
        });

        UserResponse res = authService.createDeliveryPartner(req);
        assertEquals(Role.DELIVERY_PARTNER, res.getRole());
        assertEquals(ApprovalStatus.APPROVED, res.getApprovalStatus());
        assertEquals("priya.rider@quickbite.io", res.getEmail());
        assertEquals("MG Road", res.getServiceZone());
    }
}
