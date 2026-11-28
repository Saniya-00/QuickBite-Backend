package com.quickbite.authservice.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.authservice.dto.ApprovalUpdateRequest;
import com.quickbite.authservice.dto.AuthResponse;
import com.quickbite.authservice.dto.CreateDeliveryRiderRequest;
import com.quickbite.authservice.dto.LoginRequest;
import com.quickbite.authservice.dto.ProfileUpdateRequest;
import com.quickbite.authservice.dto.RegisterRequest;
import com.quickbite.authservice.dto.UserResponse;
import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.DuplicateEmailException;
import com.quickbite.authservice.exception.ForbiddenOperationException;
import com.quickbite.authservice.exception.InvalidCredentialsException;
import com.quickbite.authservice.exception.InvalidRegistrationRoleException;
import com.quickbite.authservice.repository.UserRepository;
import com.quickbite.authservice.security.JwtUtil;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;
	private final CaptchaService captchaService;

	public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
			CaptchaService captchaService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtUtil = jwtUtil;
		this.captchaService = captchaService;
	}

	@Transactional
	public UserResponse register(RegisterRequest request) {
		captchaService.verifyCaptcha(request.getCaptchaId(), request.getCaptchaAnswer());
		Role role = request.getRole() != null ? request.getRole() : Role.CUSTOMER;
		if (role == Role.ADMIN) {
			throw new InvalidRegistrationRoleException("ADMIN role cannot be assigned during registration");
		}
		String email = request.getEmail().trim().toLowerCase();
		if (userRepository.existsByEmail(email)) {
			throw new DuplicateEmailException("Email is already registered");
		}

		User user = new User(email, passwordEncoder.encode(request.getPassword()), role);
		user.setFullName(trimOrNull(request.getFullName()));
		user.setPhone(trimOrNull(request.getPhone()));
		user.setAddress(trimOrNull(request.getAddress()));
		user.setBusinessName(trimOrNull(request.getBusinessName()));
		user.setBusinessAddress(trimOrNull(request.getBusinessAddress()));
		user.setVehicleInfo(trimOrNull(request.getVehicleInfo()));
		user.setApprovalStatus(role == Role.CUSTOMER ? ApprovalStatus.APPROVED : ApprovalStatus.PENDING);

		User saved = userRepository.save(user);
		String token = saved.getApprovalStatus() == ApprovalStatus.APPROVED
				? jwtUtil.generateToken(saved)
				: null;
		return toUserResponse(saved, token);
	}

	public AuthResponse login(LoginRequest request) {
		captchaService.verifyCaptcha(request.getCaptchaId(), request.getCaptchaAnswer());
		String email = request.getEmail().trim().toLowerCase();
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
		if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("Invalid email or password");
		}
		ApprovalStatus status = user.getApprovalStatus() != null ? user.getApprovalStatus() : ApprovalStatus.APPROVED;
		if (status == ApprovalStatus.PENDING) {
			throw new ForbiddenOperationException("Your account is pending admin approval");
		}
		if (status == ApprovalStatus.REJECTED) {
			throw new ForbiddenOperationException("Your account registration was rejected");
		}
		if (Boolean.FALSE.equals(user.getActive())) {
			throw new ForbiddenOperationException("Your account is inactive. Please complete activation from your approval email.");
		}

		Role userRole = user.getRole() != null ? user.getRole() : Role.CUSTOMER;
		String token = jwtUtil.generateToken(user);
		return new AuthResponse(
				token,
				user.getUserId(),
				user.getEmail(),
				userRole,
				status,
				user.getRestaurantId(),
				user.getFullName(),
				user.getAvailable());
	}

	public UserResponse getCurrentUser(String email) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("User not found"));
		return toUserResponse(user, null);
	}

	@Transactional
	public UserResponse updateProfile(String email, ProfileUpdateRequest request) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("User not found"));
		if (request.getFullName() != null) {
			user.setFullName(trimOrNull(request.getFullName()));
		}
		if (request.getPhone() != null) {
			user.setPhone(trimOrNull(request.getPhone()));
		}
		if (request.getAddress() != null) {
			user.setAddress(trimOrNull(request.getAddress()));
		}
		if (request.getAddressLabel() != null) {
			user.setAddressLabel(trimOrNull(request.getAddressLabel()));
		}
		if (request.getDeliveryInstructions() != null) {
			user.setDeliveryInstructions(trimOrNull(request.getDeliveryInstructions()));
		}
		if (request.getCity() != null) {
			user.setCity(trimOrNull(request.getCity()));
		}
		if (request.getAvatarUrl() != null) {
			user.setAvatarUrl(trimOrNull(request.getAvatarUrl()));
		}
		if (request.getBusinessName() != null) {
			user.setBusinessName(trimOrNull(request.getBusinessName()));
		}
		if (request.getBusinessAddress() != null) {
			user.setBusinessAddress(trimOrNull(request.getBusinessAddress()));
		}
		if (request.getCuisineType() != null) {
			user.setCuisineType(trimOrNull(request.getCuisineType()));
		}
		if (request.getFssaiLicense() != null) {
			user.setFssaiLicense(trimOrNull(request.getFssaiLicense()));
		}
		if (request.getOpeningHours() != null) {
			user.setOpeningHours(trimOrNull(request.getOpeningHours()));
		}
		if (request.getVehicleInfo() != null) {
			user.setVehicleInfo(trimOrNull(request.getVehicleInfo()));
		}
		if (request.getLicenseNumber() != null) {
			user.setLicenseNumber(trimOrNull(request.getLicenseNumber()));
		}
		if (request.getServiceZone() != null) {
			user.setServiceZone(trimOrNull(request.getServiceZone()));
		}
		if (request.getEmergencyContact() != null) {
			user.setEmergencyContact(trimOrNull(request.getEmergencyContact()));
		}
		if (request.getDepartment() != null) {
			user.setDepartment(trimOrNull(request.getDepartment()));
		}
		if (request.getAvailable() != null) {
			user.setAvailable(request.getAvailable());
		}
		return toUserResponse(userRepository.save(user), null);
	}

	@Transactional
	public UserResponse updateApproval(Long userId, ApprovalUpdateRequest request) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new InvalidCredentialsException("User not found"));
		user.setApprovalStatus(request.getApprovalStatus());
		if (request.getRestaurantId() != null) {
			user.setRestaurantId(request.getRestaurantId());
		}
		return toUserResponse(userRepository.save(user), null);
	}

	@Transactional(readOnly = true)
	public List<UserResponse> listUsers(Role role) {
		return userRepository.findAll().stream()
				.filter(u -> role == null || u.getRole() == role)
				.map(u -> toUserResponse(u, null))
				.toList();
	}

	@Transactional
	public UserResponse createDeliveryPartner(CreateDeliveryRiderRequest request) {
		String email = request.getEmail().trim().toLowerCase();
		if (userRepository.existsByEmail(email)) {
			throw new DuplicateEmailException("Email is already registered");
		}
		User rider = new User(email, passwordEncoder.encode(request.getPassword()), Role.DELIVERY_PARTNER);
		rider.setApprovalStatus(ApprovalStatus.APPROVED);
		rider.setActive(true);
		rider.setAvailable(true);
		rider.setFullName(trimOrNull(request.getFullName()));
		rider.setPhone(trimOrNull(request.getPhone()));
		rider.setVehicleInfo(trimOrNull(request.getVehicleInfo()));
		rider.setServiceZone(trimOrNull(request.getServiceZone()));
		rider.setLicenseNumber(trimOrNull(request.getLicenseNumber()));
		return toUserResponse(userRepository.save(rider), null);
	}

	private UserResponse toUserResponse(User user, String token) {
		Role role = user.getRole() != null ? user.getRole() : Role.CUSTOMER;
		ApprovalStatus status = user.getApprovalStatus() != null ? user.getApprovalStatus() : ApprovalStatus.APPROVED;
		UserResponse response = new UserResponse(user.getUserId(), user.getEmail(), role, token);
		response.setApprovalStatus(status);
		response.setFullName(user.getFullName());
		response.setPhone(user.getPhone());
		response.setAddress(user.getAddress());
		response.setBusinessName(user.getBusinessName());
		response.setBusinessAddress(user.getBusinessAddress());
		response.setVehicleInfo(user.getVehicleInfo());
		response.setRestaurantId(user.getRestaurantId());
		response.setAvailable(user.getAvailable());
		response.setAvatarUrl(user.getAvatarUrl());
		response.setAddressLabel(user.getAddressLabel());
		response.setDeliveryInstructions(user.getDeliveryInstructions());
		response.setCity(user.getCity());
		response.setCuisineType(user.getCuisineType());
		response.setFssaiLicense(user.getFssaiLicense());
		response.setOpeningHours(user.getOpeningHours());
		response.setLicenseNumber(user.getLicenseNumber());
		response.setServiceZone(user.getServiceZone());
		response.setEmergencyContact(user.getEmergencyContact());
		response.setDepartment(user.getDepartment());
		return response;
	}

	private String trimOrNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
