package com.quickbite.authservice.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.authservice.dto.AuthResponse;
import com.quickbite.authservice.dto.LoginRequest;
import com.quickbite.authservice.dto.RegisterRequest;
import com.quickbite.authservice.dto.UserResponse;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.DuplicateEmailException;
import com.quickbite.authservice.exception.InvalidCredentialsException;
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
		if (userRepository.existsByEmail(email)) {
			throw new DuplicateEmailException("Email is already registered");
		}
		User user = new User(email, passwordEncoder.encode(request.getPassword()));
		User saved = userRepository.save(user);
		return new UserResponse(saved.getUserId(), saved.getEmail());
	}

	public AuthResponse login(LoginRequest request) {
		String email = request.getEmail().trim().toLowerCase();
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
		if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("Invalid email or password");
		}
		return new AuthResponse(jwtUtil.generateToken(user.getEmail()));
	}

	public UserResponse getCurrentUser(String email) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("User not found"));
		return new UserResponse(user.getUserId(), user.getEmail());
	}
}
