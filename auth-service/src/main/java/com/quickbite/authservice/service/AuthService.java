package com.quickbite.authservice.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.authservice.dto.AuthResponse;
import com.quickbite.authservice.dto.LoginRequest;
import com.quickbite.authservice.dto.RegisterRequest;
import com.quickbite.authservice.dto.UserResponse;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.DuplicateEmailException;
import com.quickbite.authservice.exception.InvalidCredentialsException;
import com.quickbite.authservice.exception.InvalidRegistrationRoleException;
import com.quickbite.authservice.repository.UserRepository;
import com.quickbite.authservice.security.JwtUtil;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtUtil = jwtUtil;
	}

	@Transactional
	public UserResponse register(RegisterRequest request) {
		String email = request.getEmail().trim().toLowerCase();
		if (request.getRole() == Role.ADMIN) {
			throw new InvalidRegistrationRoleException("ADMIN role cannot be assigned during registration");
		}
		if (userRepository.existsByEmail(email)) {
			throw new DuplicateEmailException("Email is already registered");
		}
		Role role = request.getRole() != null ? request.getRole() : Role.CUSTOMER;
		User user = new User(email, passwordEncoder.encode(request.getPassword()), role);
		User saved = userRepository.save(user);
		return toUserResponse(saved);
	}

	public AuthResponse login(LoginRequest request) {
		String email = request.getEmail().trim().toLowerCase();
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
		if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("Invalid email or password");
		}
		Role userRole = user.getRole() != null ? user.getRole() : Role.CUSTOMER;
		if (request.getRole() != null && request.getRole() != userRole) {
			throw new InvalidCredentialsException(
					"This account is registered as " + userRole.name() + ", not " + request.getRole().name());
		}
		String token = jwtUtil.generateToken(user.getEmail(), userRole);
		return new AuthResponse(token, user.getUserId(), user.getEmail(), userRole);
	}

	public UserResponse getCurrentUser(String email) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("User not found"));
		return toUserResponse(user);
	}

	@Transactional(readOnly = true)
	public List<UserResponse> listUsers() {
		return userRepository.findAll().stream().map(this::toUserResponse).toList();
	}

	private UserResponse toUserResponse(User user) {
		Role role = user.getRole() != null ? user.getRole() : Role.CUSTOMER;
		return new UserResponse(user.getUserId(), user.getEmail(), role);
	}
}
