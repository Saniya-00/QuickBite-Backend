package com.quickbite.authservice.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.authservice.dto.ApprovalUpdateRequest;
import com.quickbite.authservice.dto.AuthResponse;
import com.quickbite.authservice.dto.CaptchaResponse;
import com.quickbite.authservice.dto.CreateDeliveryRiderRequest;
import com.quickbite.authservice.dto.LoginRequest;
import com.quickbite.authservice.dto.ProfileUpdateRequest;
import com.quickbite.authservice.dto.RegisterRequest;
import com.quickbite.authservice.dto.UserResponse;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.service.AuthService;
import com.quickbite.authservice.service.CaptchaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final CaptchaService captchaService;

	public AuthController(AuthService authService, CaptchaService captchaService) {
		this.authService = authService;
		this.captchaService = captchaService;
	}

	@GetMapping("/captcha")
	public ResponseEntity<CaptchaResponse> getCaptcha() {
		return ResponseEntity.ok(captchaService.generateCaptcha());
	}

	@PostMapping("/register")
	public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		return ResponseEntity.ok(authService.login(request));
	}

	@GetMapping("/me")
	public ResponseEntity<UserResponse> me(Authentication authentication) {
		return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
	}

	@PutMapping("/me")
	public ResponseEntity<UserResponse> updateProfile(
			Authentication authentication,
			@RequestBody ProfileUpdateRequest request) {
		return ResponseEntity.ok(authService.updateProfile(authentication.getName(), request));
	}

	@GetMapping("/users")
	public ResponseEntity<List<UserResponse>> listUsers(@RequestParam(required = false) Role role) {
		return ResponseEntity.ok(authService.listUsers(role));
	}

	@PostMapping("/users/delivery-partners")
	public ResponseEntity<UserResponse> createDeliveryPartner(
			@Valid @RequestBody CreateDeliveryRiderRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.createDeliveryPartner(request));
	}

	@PutMapping("/users/{userId}/approval")
	public ResponseEntity<UserResponse> updateApproval(
			@PathVariable Long userId,
			@Valid @RequestBody ApprovalUpdateRequest request) {
		return ResponseEntity.ok(authService.updateApproval(userId, request));
	}
}
