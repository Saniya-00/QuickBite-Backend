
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
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.DuplicateEmailException;
import com.quickbite.authservice.exception.InvalidCredentialsException;
import com.quickbite.authservice.exception.InvalidRegistrationRoleException;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.repository.UserRepository;
import com.quickbite.authservice.security.JwtUtil;
import com.quickbite.authservice.service.AuthService;

@ExtendWith(MockitoExtension.class)
class AuthServiceApplicationTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("TEST@gmail.com");
        registerRequest.setPassword("Test@123");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("TEST@gmail.com");
        loginRequest.setPassword("Test@123");
    }

    @Test
    void registerSuccessfully() {
        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Test@123"))
                .thenReturn("hashedPassword");

        User savedUser = new User("test@gmail.com", "hashedPassword");
        savedUser.setUserId(1L);

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        UserResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals(1L, response.getUserId());
        assertEquals("test@gmail.com", response.getEmail());

        verify(passwordEncoder).encode("Test@123");
        verify(userRepository).save(any(User.class));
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
        User user = new User("test@gmail.com", "hashedPassword");

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test@123", "hashedPassword"))
                .thenReturn(true);

        when(jwtUtil.generateToken("test@gmail.com", Role.CUSTOMER))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals("test-jwt-token", response.getToken());

        verify(jwtUtil).generateToken("test@gmail.com", Role.CUSTOMER);
    }

    @Test
    void loginWithIncorrectPassword() {
        User user = new User("test@gmail.com", "hashedPassword");

        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test@123", "hashedPassword"))
                .thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));

        verify(jwtUtil, never()).generateToken(any());
    }

    @Test
    void loginWithUnregisteredEmail() {
        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(loginRequest));

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtUtil, never()).generateToken(any());
    }
}
