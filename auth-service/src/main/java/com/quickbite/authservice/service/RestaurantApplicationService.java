package com.quickbite.authservice.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import feign.FeignException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.authservice.client.RestaurantClient;
import com.quickbite.authservice.dto.ActivateAccountRequest;
import com.quickbite.authservice.dto.ActivationVerifyResponse;
import com.quickbite.authservice.dto.AdminAuditLogResponse;
import com.quickbite.authservice.dto.ApplicationStatusResponse;
import com.quickbite.authservice.dto.DocumentUploadDto;
import com.quickbite.authservice.dto.RestaurantApplicationDetailResponse;
import com.quickbite.authservice.dto.RestaurantApplicationRequest;
import com.quickbite.authservice.dto.RestaurantApplicationSummaryResponse;
import com.quickbite.authservice.entity.AdminAuditLog;
import com.quickbite.authservice.entity.ApplicationDocument;
import com.quickbite.authservice.entity.ApplicationStatus;
import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.RestaurantApplication;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.BadRequestException;
import com.quickbite.authservice.exception.ConflictException;
import com.quickbite.authservice.exception.ForbiddenOperationException;
import com.quickbite.authservice.exception.TooManyRequestsException;
import com.quickbite.authservice.repository.AdminAuditLogRepository;
import com.quickbite.authservice.repository.ApplicationDocumentRepository;
import com.quickbite.authservice.repository.RestaurantApplicationRepository;
import com.quickbite.authservice.repository.UserRepository;

@Service
public class RestaurantApplicationService {

	private static final Logger log = LoggerFactory.getLogger(RestaurantApplicationService.class);
	private static final Set<String> ALLOWED_DOC_TYPES = Set.of(
			"application/pdf",
			"image/png",
			"image/jpeg",
			"image/jpg");
	private static final Set<String> ALLOWED_LOGO_TYPES = Set.of(
			"image/png",
			"image/jpeg",
			"image/jpg",
			"image/webp");
	private static final long MAX_DOC_BYTES = 5L * 1024 * 1024;
	private static final long MAX_LOGO_BYTES = 2L * 1024 * 1024;
	private static final int MAX_DOC_COUNT = 5;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final RestaurantApplicationRepository applicationRepository;
	private final ApplicationDocumentRepository documentRepository;
	private final AdminAuditLogRepository auditLogRepository;
	private final UserRepository userRepository;
	private final RestaurantClient restaurantClient;
	private final EmailService emailService;
	private final PasswordEncoder passwordEncoder;
	private final long activationExpiryHours;
	private final long resendCooldownSeconds;

	public RestaurantApplicationService(
			RestaurantApplicationRepository applicationRepository,
			ApplicationDocumentRepository documentRepository,
			AdminAuditLogRepository auditLogRepository,
			UserRepository userRepository,
			RestaurantClient restaurantClient,
			EmailService emailService,
			PasswordEncoder passwordEncoder,
			@Value("${quickbite.activation.expiry-hours:24}") long activationExpiryHours,
			@Value("${quickbite.activation.resend-cooldown-seconds:60}") long resendCooldownSeconds) {
		this.applicationRepository = applicationRepository;
		this.documentRepository = documentRepository;
		this.auditLogRepository = auditLogRepository;
		this.userRepository = userRepository;
		this.restaurantClient = restaurantClient;
		this.emailService = emailService;
		this.passwordEncoder = passwordEncoder;
		this.activationExpiryHours = activationExpiryHours;
		this.resendCooldownSeconds = resendCooldownSeconds;
	}

	@Transactional
	public RestaurantApplicationSummaryResponse submitApplication(RestaurantApplicationRequest request) {
		String email = normalizeEmail(request.getEmail());
		String phone = normalizePhone(request.getPhone());
		String businessRegId = normalizeBusinessId(request.getBusinessRegistrationId());
		String foodLicense = request.getFoodLicenseNumber().trim().toUpperCase(Locale.ROOT);
		String normalizedRestaurantName = request.getRestaurantName().trim();
		String normalizedCity = request.getCity().trim();

		validateLogo(request.getLogoDataUrl(), request.getLogoFileName());
		List<ValidatedDocument> validatedDocs = validateDocuments(request.getDocuments());

		checkExistingUsersAndRestaurants(email, phone, normalizedRestaurantName, normalizedCity);

		Optional<RestaurantApplication> byEmailOpt = applicationRepository.findByEmail(email);
		Optional<RestaurantApplication> byPhoneOpt = applicationRepository.findByPhone(phone);
		Optional<RestaurantApplication> byBizOpt = applicationRepository.findByBusinessRegistrationId(businessRegId);

		Long ownId = byEmailOpt.map(RestaurantApplication::getApplicationId).orElse(null);
		if (byPhoneOpt.isPresent() && !byPhoneOpt.get().getApplicationId().equals(ownId)) {
			throw new ConflictException(
					"A restaurant application using one or more of these registration details is already on file.",
					"DUPLICATE_APPLICATION_DETAILS",
					null,
					null);
		}
		if (byBizOpt.isPresent() && !byBizOpt.get().getApplicationId().equals(ownId)) {
			throw new ConflictException(
					"A restaurant application using one or more of these registration details is already on file.",
					"DUPLICATE_APPLICATION_DETAILS",
					null,
					null);
		}

		Instant now = Instant.now();
		RestaurantApplication application;
		boolean isResubmission = false;

		if (byEmailOpt.isPresent()) {
			RestaurantApplication existing = byEmailOpt.get();
			if (existing.getStatus() == ApplicationStatus.PENDING) {
				throw new ConflictException(
						"Your application (" + existing.getApplicationCode() + ") is currently pending admin review.",
						"APPLICATION_PENDING",
						existing.getApplicationCode(),
						ApplicationStatus.PENDING.name());
			}
			if (existing.getStatus() == ApplicationStatus.APPROVED) {
				if (existing.getUserId() != null) {
					throw new ConflictException(
							"Your restaurant account is already approved and active. Please sign in.",
							"ACCOUNT_EXISTS_LOGIN",
							existing.getApplicationCode(),
							ApplicationStatus.APPROVED.name());
				}
				throw new ConflictException(
						"Your application (" + existing.getApplicationCode() + ") has already been approved. Check your email for the activation link.",
						"APPLICATION_APPROVED",
						existing.getApplicationCode(),
						ApplicationStatus.APPROVED.name());
			}
			if (existing.getStatus() == ApplicationStatus.REMOVED) {
				throw new ConflictException(
						"Your restaurant partnership (" + existing.getApplicationCode() + ") was removed by QuickBite Admin. Please contact Partner Support.",
						"APPLICATION_REMOVED",
						existing.getApplicationCode(),
						ApplicationStatus.REMOVED.name());
			}

			// Existing status is REJECTED -> allow policy-compliant resubmission
			isResubmission = true;
			application = existing;
			documentRepository.deleteByApplicationApplicationId(application.getApplicationId());
			documentRepository.flush();
			application.setResubmitted(true);
			application.setSubmissionCount((application.getSubmissionCount() != null ? application.getSubmissionCount() : 1) + 1);
			application.setStatus(ApplicationStatus.PENDING);
			application.setRejectionReason(null);
			application.setDecidedAt(null);
			application.setDecidedByAdminEmail(null);
			application.setDecidedByAdminId(null);
			application.setActivationTokenHash(null);
			application.setActivationTokenExpiresAt(null);
			application.setActivationTokenUsed(false);
		} else {
			application = new RestaurantApplication();
			application.setApplicationCode(generateApplicationCode());
			application.setStatus(ApplicationStatus.PENDING);
			application.setResubmitted(false);
			application.setSubmissionCount(1);
			application.setActivationTokenUsed(false);
			application.setCreatedAt(now);
		}

		application.setRestaurantName(normalizedRestaurantName);
		application.setOwnerFullName(request.getOwnerFullName().trim());
		application.setEmail(email);
		application.setPhone(phone);
		application.setAddress(request.getAddress().trim());
		application.setCity(normalizedCity);
		application.setPostalCode(request.getPostalCode().trim());
		application.setCuisineType(request.getCuisineType().trim());
		application.setBusinessRegistrationId(businessRegId);
		application.setFoodLicenseNumber(foodLicense);
		application.setDescription(request.getDescription().trim());
		application.setLogoDataUrl(isNonBlank(request.getLogoDataUrl()) ? request.getLogoDataUrl().trim() : null);
		application.setLogoFileName(isNonBlank(request.getLogoFileName()) ? sanitizeFileName(request.getLogoFileName()) : null);
		application.setUpdatedAt(now);

		RestaurantApplication saved = applicationRepository.save(application);
		for (ValidatedDocument doc : validatedDocs) {
			ApplicationDocument entity = new ApplicationDocument();
			entity.setApplication(saved);
			entity.setFileName(doc.fileName());
			entity.setContentType(doc.contentType());
			entity.setFileSizeBytes(doc.sizeBytes());
			entity.setContentDataUrl(doc.dataUrl());
			documentRepository.save(entity);
		}

		String adminEmailStatus = emailService.sendAdminNewApplicationNotifications(saved);
		saved.setAdminEmailDeliveryStatus(adminEmailStatus);
		saved = applicationRepository.save(saved);

		recordAuditLog(
				saved,
				null,
				email,
				isResubmission ? "RESUBMITTED" : "SUBMITTED",
				"Admin email notification: " + adminEmailStatus);

		return toSummaryResponse(saved);
	}

	@Transactional(readOnly = true)
	public ApplicationStatusResponse checkApplicationStatus(String applicationCode, String email) {
		if (!isNonBlank(applicationCode) || !isNonBlank(email)) {
			throw new BadRequestException("Both applicationCode and registered email are required");
		}
		String code = applicationCode.trim().toUpperCase(Locale.ROOT);
		String normalizedEmail = normalizeEmail(email);
		RestaurantApplication app = applicationRepository.findByApplicationCodeAndEmail(code, normalizedEmail)
				.orElseThrow(() -> new BadRequestException("No matching restaurant application found for that ID and email"));

		ApplicationStatusResponse response = new ApplicationStatusResponse();
		response.setApplicationCode(app.getApplicationCode());
		response.setRestaurantName(app.getRestaurantName());
		response.setEmail(app.getEmail());
		response.setStatus(app.getStatus());
		response.setResubmitted(app.getResubmitted());
		response.setSubmissionCount(app.getSubmissionCount());
		response.setAccountStatus(computeAccountStatus(app));
		response.setRejectionReason(
				(app.getStatus() == ApplicationStatus.REJECTED || app.getStatus() == ApplicationStatus.REMOVED)
						? app.getRejectionReason()
						: null);
		response.setSubmittedAt(app.getCreatedAt());
		response.setDecidedAt(app.getDecidedAt());
		response.setNextStepMessage(buildNextStepMessage(app));
		return response;
	}

	@Transactional(readOnly = true)
	public List<RestaurantApplicationSummaryResponse> listApplications(String filter) {
		List<RestaurantApplication> apps;
		String normalized = filter == null ? "ALL" : filter.trim().toUpperCase(Locale.ROOT);
		switch (normalized) {
		case "PENDING" -> apps = applicationRepository.findByStatusOrderByCreatedAtDesc(ApplicationStatus.PENDING);
		case "APPROVED" -> apps = applicationRepository.findByStatusOrderByCreatedAtDesc(ApplicationStatus.APPROVED);
		case "REJECTED" -> apps = applicationRepository.findByStatusOrderByCreatedAtDesc(ApplicationStatus.REJECTED);
		case "REMOVED" -> apps = applicationRepository.findByStatusOrderByCreatedAtDesc(ApplicationStatus.REMOVED);
		case "RESUBMITTED" -> apps = applicationRepository.findByResubmittedTrueOrderByUpdatedAtDesc();
		case "ALL" -> apps = applicationRepository.findAllByOrderByCreatedAtDesc();
		default -> throw new BadRequestException("Unsupported application filter: " + filter);
		}
		return apps.stream().map(this::toSummaryResponse).toList();
	}

	@Transactional(readOnly = true)
	public RestaurantApplicationDetailResponse getApplicationDetail(Long applicationId) {
		RestaurantApplication app = applicationRepository.findById(applicationId)
				.orElseThrow(() -> new BadRequestException("Application not found"));
		return toDetailResponse(app);
	}

	@Transactional(readOnly = true)
	public DecodedDocument downloadDocument(Long applicationId, Long documentId) {
		ApplicationDocument doc = documentRepository.findByDocumentIdAndApplicationApplicationId(documentId, applicationId)
				.orElseThrow(() -> new BadRequestException("Document not found for this application"));
		ParsedDataUrl parsed = parseDataUrl(doc.getContentDataUrl());
		return new DecodedDocument(doc.getFileName(), doc.getContentType(), parsed.bytes());
	}

	@Transactional
	public RestaurantApplicationDetailResponse approveApplication(Long applicationId, String adminEmail) {
		User admin = requireAdminUser(adminEmail);
		RestaurantApplication app = applicationRepository.findById(applicationId)
				.orElseThrow(() -> new BadRequestException("Application not found"));

		if (app.getStatus() != ApplicationStatus.PENDING) {
			throw new ConflictException(
					"Application " + app.getApplicationCode() + " already has decision " + app.getStatus(),
					"ALREADY_DECIDED",
					app.getApplicationCode(),
					app.getStatus().name());
		}

		Instant now = Instant.now();
		String rawToken = generateActivationToken();
		app.setStatus(ApplicationStatus.APPROVED);
		app.setRejectionReason(null);
		app.setDecidedByAdminId(admin.getUserId());
		app.setDecidedByAdminEmail(admin.getEmail());
		app.setDecidedAt(now);
		app.setActivationTokenHash(sha256Hex(rawToken));
		app.setActivationTokenExpiresAt(now.plus(activationExpiryHours, ChronoUnit.HOURS));
		app.setActivationTokenUsed(false);
		app.setLastActivationEmailSentAt(now);
		app.setUpdatedAt(now);

		RestaurantApplication saved = applicationRepository.saveAndFlush(app);
		String emailStatus = emailService.sendApprovalActivationEmail(saved, rawToken);
		saved.setApplicantEmailDeliveryStatus(emailStatus);
		saved = applicationRepository.save(saved);

		recordAuditLog(
				saved,
				admin.getUserId(),
				admin.getEmail(),
				"APPROVED",
				"Activation email: " + emailStatus);

		return toDetailResponse(saved);
	}

	@Transactional
	public RestaurantApplicationDetailResponse rejectApplication(Long applicationId, String adminEmail, String reason) {
		User admin = requireAdminUser(adminEmail);
		RestaurantApplication app = applicationRepository.findById(applicationId)
				.orElseThrow(() -> new BadRequestException("Application not found"));

		if (app.getStatus() != ApplicationStatus.PENDING) {
			throw new ConflictException(
					"Application " + app.getApplicationCode() + " already has decision " + app.getStatus(),
					"ALREADY_DECIDED",
					app.getApplicationCode(),
					app.getStatus().name());
		}

		String trimmedReason = reason == null ? "" : reason.trim();
		if (trimmedReason.length() < 5) {
			throw new BadRequestException("Rejection reason must be at least 5 characters");
		}

		Instant now = Instant.now();
		app.setStatus(ApplicationStatus.REJECTED);
		app.setRejectionReason(trimmedReason);
		app.setDecidedByAdminId(admin.getUserId());
		app.setDecidedByAdminEmail(admin.getEmail());
		app.setDecidedAt(now);
		app.setActivationTokenHash(null);
		app.setActivationTokenExpiresAt(null);
		app.setActivationTokenUsed(false);
		app.setUpdatedAt(now);

		RestaurantApplication saved = applicationRepository.saveAndFlush(app);
		String emailStatus = emailService.sendRejectionEmail(saved);
		saved.setApplicantEmailDeliveryStatus(emailStatus);
		saved = applicationRepository.save(saved);

		recordAuditLog(
				saved,
				admin.getUserId(),
				admin.getEmail(),
				"REJECTED",
				trimmedReason);

		return toDetailResponse(saved);
	}

	@Transactional
	public RestaurantApplicationDetailResponse resendActivationEmail(Long applicationId, String adminEmail) {
		User admin = requireAdminUser(adminEmail);
		RestaurantApplication app = applicationRepository.findById(applicationId)
				.orElseThrow(() -> new BadRequestException("Application not found"));

		if (app.getStatus() != ApplicationStatus.APPROVED) {
			throw new ConflictException(
					"Activation email can only be resent for APPROVED applications",
					"NOT_APPROVED",
					app.getApplicationCode(),
					app.getStatus().name());
		}
		if (app.getUserId() != null || Boolean.TRUE.equals(app.getActivationTokenUsed())) {
			throw new ConflictException(
					"This restaurant account has already been activated",
					"ALREADY_ACTIVATED",
					app.getApplicationCode(),
					"ACTIVE");
		}

		Instant now = Instant.now();
		if (app.getLastActivationEmailSentAt() != null) {
			long elapsed = Duration.between(app.getLastActivationEmailSentAt(), now).getSeconds();
			if (elapsed < resendCooldownSeconds) {
				long remaining = resendCooldownSeconds - elapsed;
				throw new TooManyRequestsException(
						"Please wait " + remaining + " seconds before resending the activation email");
			}
		}

		String rawToken = generateActivationToken();
		app.setActivationTokenHash(sha256Hex(rawToken));
		app.setActivationTokenExpiresAt(now.plus(activationExpiryHours, ChronoUnit.HOURS));
		app.setActivationTokenUsed(false);
		app.setLastActivationEmailSentAt(now);
		app.setUpdatedAt(now);

		RestaurantApplication saved = applicationRepository.save(app);
		String emailStatus = emailService.sendApprovalActivationEmail(saved, rawToken);
		saved.setApplicantEmailDeliveryStatus(emailStatus);
		saved = applicationRepository.save(saved);

		recordAuditLog(
				saved,
				admin.getUserId(),
				admin.getEmail(),
				"RESENT_ACTIVATION",
				"Activation email: " + emailStatus);

		return toDetailResponse(saved);
	}

	@Transactional
	public RestaurantApplicationDetailResponse removeApprovedApplication(
			Long applicationId,
			String adminEmail,
			String reason) {
		User admin = requireAdminUser(adminEmail);
		RestaurantApplication app = applicationRepository.findById(applicationId)
				.orElseThrow(() -> new BadRequestException("Application not found"));

		if (app.getStatus() != ApplicationStatus.APPROVED) {
			throw new ConflictException(
					"Only approved applications or active restaurants can be removed (current status: " + app.getStatus() + ")",
					"INVALID_STATUS_FOR_REMOVAL",
					app.getApplicationCode(),
					app.getStatus().name());
		}

		String trimmedReason = validateRemovalReason(reason);
		RemovalOutcome outcome = performPartnershipRemoval(
				admin,
				app,
				app.getRestaurantId(),
				app.getUserId(),
				app.getEmail(),
				app.getRestaurantName(),
				app.getOwnerFullName(),
				trimmedReason);

		return toDetailResponse(outcome.updatedApplication());
	}

	@Transactional
	public Map<String, Object> removeRestaurantById(Long restaurantId, String adminEmail, String reason) {
		User admin = requireAdminUser(adminEmail);
		String trimmedReason = validateRemovalReason(reason);

		RestaurantClient.RemoteRestaurantDto remoteRestaurant;
		try {
			remoteRestaurant = restaurantClient.getRestaurant(restaurantId);
		} catch (FeignException.NotFound ex) {
			throw new BadRequestException("Restaurant #" + restaurantId + " not found");
		}
		if (remoteRestaurant == null) {
			throw new BadRequestException("Restaurant #" + restaurantId + " not found");
		}

		RestaurantApplication app = applicationRepository.findByRestaurantId(restaurantId).orElse(null);
		if (app == null && remoteRestaurant.ownerUserId() != null) {
			app = applicationRepository.findByUserId(remoteRestaurant.ownerUserId()).orElse(null);
		}

		Long ownerUserId = app != null && app.getUserId() != null ? app.getUserId() : remoteRestaurant.ownerUserId();
		User ownerUser = ownerUserId != null ? userRepository.findById(ownerUserId).orElse(null) : null;
		if (ownerUser == null) {
			List<User> linked = userRepository.findByRestaurantId(restaurantId);
			if (!linked.isEmpty()) {
				ownerUser = linked.get(0);
				ownerUserId = ownerUser.getUserId();
			}
		}

		String targetEmail = app != null
				? app.getEmail()
				: (ownerUser != null ? ownerUser.getEmail() : null);
		String ownerName = app != null
				? app.getOwnerFullName()
				: (ownerUser != null ? ownerUser.getFullName() : null);
		String restaurantName = remoteRestaurant.name() != null
				? remoteRestaurant.name()
				: (app != null ? app.getRestaurantName() : "Restaurant #" + restaurantId);

		RemovalOutcome outcome = performPartnershipRemoval(
				admin,
				app,
				restaurantId,
				ownerUserId,
				targetEmail,
				restaurantName,
				ownerName,
				trimmedReason);

		Map<String, Object> result = new LinkedHashMap<>();
		result.put("message", "Restaurant removed and partner notified");
		result.put("restaurantId", restaurantId);
		result.put("restaurantName", restaurantName);
		result.put("email", targetEmail);
		result.put("emailDeliveryStatus", outcome.emailStatus());
		if (outcome.updatedApplication() != null) {
			result.put("applicationId", outcome.updatedApplication().getApplicationId());
			result.put("applicationCode", outcome.updatedApplication().getApplicationCode());
		}
		return result;
	}

	private RemovalOutcome performPartnershipRemoval(
			User admin,
			RestaurantApplication app,
			Long restaurantId,
			Long ownerUserId,
			String targetEmail,
			String restaurantName,
			String ownerName,
			String trimmedReason) {
		if (restaurantId != null) {
			try {
				restaurantClient.deleteRestaurant(restaurantId, Role.ADMIN.name());
			} catch (FeignException.NotFound ex) {
				log.warn("Restaurant #{} was already absent in restaurant-service during removal", restaurantId);
			}
		}

		Set<Long> userIdsToDeactivate = new LinkedHashSet<>();
		if (ownerUserId != null) {
			userIdsToDeactivate.add(ownerUserId);
		}
		if (restaurantId != null) {
			userRepository.findByRestaurantId(restaurantId).forEach(u -> userIdsToDeactivate.add(u.getUserId()));
		}
		if (isNonBlank(targetEmail)) {
			userRepository.findByEmail(normalizeEmail(targetEmail)).ifPresent(u -> userIdsToDeactivate.add(u.getUserId()));
		}

		for (Long uid : userIdsToDeactivate) {
			userRepository.findById(uid).ifPresent(u -> {
				if (u.getRole() != Role.ADMIN) {
					u.setActive(false);
					u.setApprovalStatus(ApprovalStatus.REJECTED);
					u.setRestaurantId(null);
					userRepository.save(u);
				}
			});
		}

		String appCode = app != null ? app.getApplicationCode() : "REST-" + restaurantId;
		String emailStatus = emailService.sendPartnershipRemovedEmail(
				targetEmail,
				restaurantName,
				ownerName,
				app != null ? app.getApplicationCode() : null,
				trimmedReason);

		Instant now = Instant.now();
		RestaurantApplication savedApp = null;
		if (app != null) {
			app.setStatus(ApplicationStatus.REMOVED);
			app.setRejectionReason(trimmedReason);
			app.setDecidedByAdminId(admin.getUserId());
			app.setDecidedByAdminEmail(admin.getEmail());
			app.setDecidedAt(now);
			app.setActivationTokenHash(null);
			app.setActivationTokenExpiresAt(null);
			app.setActivationTokenUsed(false);
			app.setRestaurantId(null);
			app.setApplicantEmailDeliveryStatus(emailStatus);
			app.setUpdatedAt(now);
			savedApp = applicationRepository.save(app);
		}

		AdminAuditLog logEntry = new AdminAuditLog();
		logEntry.setApplicationId(savedApp != null ? savedApp.getApplicationId() : (restaurantId != null ? restaurantId : 0L));
		logEntry.setApplicationCode(appCode);
		logEntry.setAdminUserId(admin.getUserId());
		logEntry.setAdminEmail(admin.getEmail());
		logEntry.setDecision("REMOVED");
		logEntry.setReason(trimmedReason + " | Removal email: " + emailStatus);
		logEntry.setCreatedAt(now);
		auditLogRepository.save(logEntry);

		return new RemovalOutcome(savedApp, emailStatus);
	}

	private static String validateRemovalReason(String reason) {
		String trimmed = reason == null ? "" : reason.trim();
		if (trimmed.length() < 5) {
			throw new BadRequestException("Removal reason must be at least 5 characters");
		}
		return trimmed;
	}

	private record RemovalOutcome(RestaurantApplication updatedApplication, String emailStatus) {
	}

	@Transactional(readOnly = true)
	public ActivationVerifyResponse verifyActivationToken(String rawToken) {
		RestaurantApplication app = validateActiveToken(rawToken);
		return new ActivationVerifyResponse(
				true,
				app.getApplicationCode(),
				app.getRestaurantName(),
				app.getOwnerFullName(),
				app.getEmail(),
				app.getActivationTokenExpiresAt());
	}

	@Transactional
	public Map<String, Object> activateAccount(ActivateAccountRequest request) {
		RestaurantApplication app = validateActiveToken(request.getToken());
		String providedEmail = normalizeEmail(request.getEmail());
		if (!providedEmail.equals(app.getEmail())) {
			throw new BadRequestException("The email entered does not match the approved restaurant email");
		}
		if (userRepository.findByEmail(app.getEmail()).isPresent()) {
			throw new ConflictException(
					"An account for this email already exists. Please log in.",
					"ACCOUNT_EXISTS_LOGIN",
					app.getApplicationCode(),
					"ACTIVE");
		}

		User user = new User(app.getEmail(), passwordEncoder.encode(request.getPassword()), Role.RESTAURANT);
		user.setApprovalStatus(ApprovalStatus.APPROVED);
		user.setActive(true);
		user.setAvailable(true);
		user.setFullName(app.getOwnerFullName());
		user.setPhone(app.getPhone());
		user.setAddress(app.getAddress() + ", " + app.getCity() + " - " + app.getPostalCode());
		user.setBusinessName(app.getRestaurantName());
		user.setBusinessAddress(app.getAddress());
		user.setCity(app.getCity());
		user.setCuisineType(app.getCuisineType());
		user.setFssaiLicense(app.getFoodLicenseNumber());
		user.setAvatarUrl(app.getLogoDataUrl());

		User savedUser = userRepository.save(user);

		RestaurantClient.RemoteRestaurantDto remoteRestaurant = restaurantClient.createRestaurant(
				new RestaurantClient.CreateRemoteRestaurantRequest(
						app.getRestaurantName(),
						app.getAddress() + ", " + app.getCity() + " - " + app.getPostalCode()),
				savedUser.getUserId(),
				Role.RESTAURANT.name());

		if (remoteRestaurant == null || remoteRestaurant.restaurantId() == null) {
			throw new IllegalStateException("Failed to provision restaurant entity during activation");
		}

		savedUser.setRestaurantId(remoteRestaurant.restaurantId());
		userRepository.save(savedUser);

		Instant now = Instant.now();
		app.setUserId(savedUser.getUserId());
		app.setRestaurantId(remoteRestaurant.restaurantId());
		app.setActivationTokenUsed(true);
		app.setActivationTokenHash(null);
		app.setUpdatedAt(now);
		applicationRepository.save(app);

		recordAuditLog(
				app,
				savedUser.getUserId(),
				savedUser.getEmail(),
				"ACTIVATED",
				"Provisioned restaurantId=" + remoteRestaurant.restaurantId());

		return Map.of(
				"message", "Restaurant account activated successfully. You can now log in.",
				"applicationCode", app.getApplicationCode(),
				"email", savedUser.getEmail(),
				"userId", savedUser.getUserId(),
				"restaurantId", remoteRestaurant.restaurantId(),
				"role", Role.RESTAURANT.name());
	}

	@Transactional(readOnly = true)
	public List<AdminAuditLogResponse> listAllAuditLogs() {
		return auditLogRepository.findAllByOrderByCreatedAtDesc().stream()
				.map(this::toAuditLogResponse)
				.toList();
	}

	private RestaurantApplication validateActiveToken(String rawToken) {
		if (!isNonBlank(rawToken)) {
			throw new BadRequestException("Activation token is missing");
		}
		String hash = sha256Hex(rawToken.trim());
		RestaurantApplication app = applicationRepository.findByActivationTokenHash(hash)
				.orElseThrow(() -> new BadRequestException("Invalid or already used activation token"));

		if (app.getStatus() != ApplicationStatus.APPROVED) {
			throw new BadRequestException("This application is not approved for activation");
		}
		if (Boolean.TRUE.equals(app.getActivationTokenUsed()) || app.getUserId() != null) {
			throw new BadRequestException("This activation link has already been used. Please log in.");
		}
		if (app.getActivationTokenExpiresAt() == null || Instant.now().isAfter(app.getActivationTokenExpiresAt())) {
			throw new BadRequestException("This activation link has expired. Ask an administrator to resend it.");
		}
		return app;
	}

	private void checkExistingUsersAndRestaurants(
			String normalizedEmail,
			String normalizedPhone,
			String restaurantName,
			String city) {
		Optional<User> userByEmail = userRepository.findByEmail(normalizedEmail);
		if (userByEmail.isPresent()) {
			User existing = userByEmail.get();
			if (existing.getApprovalStatus() == ApprovalStatus.APPROVED && !Boolean.FALSE.equals(existing.getActive())) {
				throw new ConflictException(
						"An account with this email is already active. Please sign in instead.",
						"ACCOUNT_EXISTS_LOGIN",
						null,
						"ACTIVE");
			}
			throw new ConflictException(
					"An account registration for these details already exists. Please sign in or contact support.",
					"ACCOUNT_EXISTS",
					null,
					existing.getApprovalStatus() != null ? existing.getApprovalStatus().name() : "PENDING");
		}

		for (User existing : userRepository.findAll()) {
			if (existing.getPhone() != null && normalizePhoneOrNull(existing.getPhone()).equals(normalizedPhone)) {
				throw new ConflictException(
						"An active or registered account already matches this contact number. Please sign in if this is your account.",
						"ACCOUNT_EXISTS_LOGIN",
						null,
						"ACTIVE");
			}
		}

		try {
			List<RestaurantClient.RemoteRestaurantDto> restaurants = restaurantClient.listRestaurants();
			if (restaurants != null) {
				String targetName = restaurantName.toLowerCase(Locale.ROOT);
				String targetCity = city.toLowerCase(Locale.ROOT);
				boolean matched = restaurants.stream().anyMatch(r -> r.name() != null
						&& r.name().trim().toLowerCase(Locale.ROOT).equals(targetName)
						&& r.location() != null
						&& r.location().toLowerCase(Locale.ROOT).contains(targetCity));
				if (matched) {
					throw new ConflictException(
							"A matching active restaurant already exists on QuickBite. Please sign in to manage your restaurant.",
							"ACCOUNT_EXISTS_LOGIN",
							null,
							"ACTIVE");
				}
			}
		} catch (ConflictException ex) {
			throw ex;
		} catch (Exception ex) {
			log.warn("Skipped remote restaurant duplicate lookup because restaurant-service was unavailable: {}", ex.getMessage());
		}
	}

	private void validateLogo(String logoDataUrl, String logoFileName) {
		if (!isNonBlank(logoDataUrl)) {
			return;
		}
		ParsedDataUrl parsed = parseDataUrl(logoDataUrl);
		if (!ALLOWED_LOGO_TYPES.contains(parsed.contentType())) {
			throw new BadRequestException("Logo must be PNG, JPEG, or WEBP format");
		}
		if (parsed.bytes().length == 0 || parsed.bytes().length > MAX_LOGO_BYTES) {
			throw new BadRequestException("Restaurant logo must be under 2 MB");
		}
		if (isNonBlank(logoFileName) && logoFileName.length() > 180) {
			throw new BadRequestException("Logo file name is too long");
		}
	}

	private List<ValidatedDocument> validateDocuments(List<DocumentUploadDto> docs) {
		if (docs == null || docs.isEmpty()) {
			throw new BadRequestException("At least one supporting document (PDF, PNG, or JPEG) is required");
		}
		if (docs.size() > MAX_DOC_COUNT) {
			throw new BadRequestException("At most " + MAX_DOC_COUNT + " supporting documents may be uploaded");
		}

		List<ValidatedDocument> validated = new ArrayList<>();
		for (DocumentUploadDto doc : docs) {
			if (!isNonBlank(doc.getContentDataUrl())) {
				throw new BadRequestException("Supporting document \"" + doc.getFileName() + "\" has no content");
			}
			ParsedDataUrl parsed = parseDataUrl(doc.getContentDataUrl());
			String contentType = parsed.contentType();
			if (!ALLOWED_DOC_TYPES.contains(contentType)) {
				throw new BadRequestException(
						"Unsupported document format for \"" + doc.getFileName() + "\". Allowed formats: PDF, PNG, JPEG");
			}
			if (parsed.bytes().length == 0 || parsed.bytes().length > MAX_DOC_BYTES) {
				throw new BadRequestException(
						"Document \"" + doc.getFileName() + "\" exceeds the 5 MB limit");
			}
			validated.add(new ValidatedDocument(
					sanitizeFileName(doc.getFileName()),
					contentType,
					(long) parsed.bytes().length,
					doc.getContentDataUrl().trim()));
		}
		return validated;
	}

	private ParsedDataUrl parseDataUrl(String dataUrl) {
		String trimmed = dataUrl.trim();
		if (!trimmed.startsWith("data:") || !trimmed.contains(";base64,")) {
			throw new BadRequestException("Uploaded files must be valid base64 data URLs");
		}
		int commaIdx = trimmed.indexOf(";base64,");
		String mime = trimmed.substring(5, commaIdx).trim().toLowerCase(Locale.ROOT);
		String base64 = trimmed.substring(commaIdx + 8);
		try {
			byte[] decoded = Base64.getDecoder().decode(base64);
			return new ParsedDataUrl(mime, decoded);
		} catch (IllegalArgumentException ex) {
			throw new BadRequestException("Uploaded file contains invalid base64 content");
		}
	}

	private User requireAdminUser(String adminEmail) {
		User admin = userRepository.findByEmail(normalizeEmail(adminEmail))
				.orElseThrow(() -> new ForbiddenOperationException("Admin account not found"));
		if (admin.getRole() != Role.ADMIN) {
			throw new ForbiddenOperationException("Only ADMIN users may perform this action");
		}
		return admin;
	}

	private void recordAuditLog(
			RestaurantApplication app,
			Long adminUserId,
			String actorEmail,
			String decision,
			String reason) {
		AdminAuditLog logEntry = new AdminAuditLog();
		logEntry.setApplicationId(app.getApplicationId());
		logEntry.setApplicationCode(app.getApplicationCode());
		logEntry.setAdminUserId(adminUserId);
		logEntry.setAdminEmail(actorEmail);
		logEntry.setDecision(decision);
		logEntry.setReason(reason);
		logEntry.setCreatedAt(Instant.now());
		auditLogRepository.save(logEntry);
	}

	private RestaurantApplicationSummaryResponse toSummaryResponse(RestaurantApplication app) {
		RestaurantApplicationSummaryResponse dto = new RestaurantApplicationSummaryResponse();
		dto.setApplicationId(app.getApplicationId());
		dto.setApplicationCode(app.getApplicationCode());
		dto.setRestaurantName(app.getRestaurantName());
		dto.setOwnerFullName(app.getOwnerFullName());
		dto.setEmail(app.getEmail());
		dto.setPhone(app.getPhone());
		dto.setCity(app.getCity());
		dto.setCuisineType(app.getCuisineType());
		dto.setStatus(app.getStatus());
		dto.setResubmitted(app.getResubmitted());
		dto.setSubmissionCount(app.getSubmissionCount());
		dto.setAccountStatus(computeAccountStatus(app));
		dto.setRestaurantId(app.getRestaurantId());
		dto.setCreatedAt(app.getCreatedAt());
		dto.setDecidedAt(app.getDecidedAt());
		dto.setAdminEmailDeliveryStatus(app.getAdminEmailDeliveryStatus());
		dto.setApplicantEmailDeliveryStatus(app.getApplicantEmailDeliveryStatus());
		return dto;
	}

	private RestaurantApplicationDetailResponse toDetailResponse(RestaurantApplication app) {
		RestaurantApplicationDetailResponse dto = new RestaurantApplicationDetailResponse();
		dto.setApplicationId(app.getApplicationId());
		dto.setApplicationCode(app.getApplicationCode());
		dto.setRestaurantName(app.getRestaurantName());
		dto.setOwnerFullName(app.getOwnerFullName());
		dto.setEmail(app.getEmail());
		dto.setPhone(app.getPhone());
		dto.setAddress(app.getAddress());
		dto.setCity(app.getCity());
		dto.setPostalCode(app.getPostalCode());
		dto.setCuisineType(app.getCuisineType());
		dto.setBusinessRegistrationId(app.getBusinessRegistrationId());
		dto.setFoodLicenseNumber(app.getFoodLicenseNumber());
		dto.setDescription(app.getDescription());
		dto.setLogoDataUrl(app.getLogoDataUrl());
		dto.setLogoFileName(app.getLogoFileName());
		dto.setStatus(app.getStatus());
		dto.setResubmitted(app.getResubmitted());
		dto.setSubmissionCount(app.getSubmissionCount());
		dto.setRejectionReason(app.getRejectionReason());
		dto.setAccountStatus(computeAccountStatus(app));
		dto.setUserId(app.getUserId());
		dto.setRestaurantId(app.getRestaurantId());
		dto.setDecidedByAdminId(app.getDecidedByAdminId());
		dto.setDecidedByAdminEmail(app.getDecidedByAdminEmail());
		dto.setDecidedAt(app.getDecidedAt());
		dto.setActivationTokenExpiresAt(app.getActivationTokenExpiresAt());
		dto.setActivationTokenUsed(app.getActivationTokenUsed());
		dto.setAdminEmailDeliveryStatus(app.getAdminEmailDeliveryStatus());
		dto.setApplicantEmailDeliveryStatus(app.getApplicantEmailDeliveryStatus());
		dto.setCreatedAt(app.getCreatedAt());
		dto.setUpdatedAt(app.getUpdatedAt());

		List<DocumentUploadDto> docDtos = documentRepository.findByApplicationApplicationId(app.getApplicationId()).stream()
				.map(doc -> new DocumentUploadDto(
						doc.getDocumentId(),
						doc.getFileName(),
						doc.getContentType(),
						doc.getFileSizeBytes(),
						doc.getContentDataUrl()))
				.toList();
		dto.setDocuments(docDtos);

		List<AdminAuditLogResponse> logs = auditLogRepository.findByApplicationIdOrderByCreatedAtDesc(app.getApplicationId()).stream()
				.map(this::toAuditLogResponse)
				.toList();
		dto.setAuditLogs(logs);
		return dto;
	}

	private AdminAuditLogResponse toAuditLogResponse(AdminAuditLog entry) {
		AdminAuditLogResponse dto = new AdminAuditLogResponse();
		dto.setLogId(entry.getLogId());
		dto.setApplicationId(entry.getApplicationId());
		dto.setApplicationCode(entry.getApplicationCode());
		dto.setAdminUserId(entry.getAdminUserId());
		dto.setAdminEmail(entry.getAdminEmail());
		dto.setDecision(entry.getDecision());
		dto.setReason(entry.getReason());
		dto.setCreatedAt(entry.getCreatedAt());
		return dto;
	}

	private String computeAccountStatus(RestaurantApplication app) {
		if (app.getStatus() == ApplicationStatus.REMOVED) {
			return "REMOVED";
		}
		if (app.getUserId() != null && Boolean.TRUE.equals(app.getActivationTokenUsed())) {
			return "ACTIVE";
		}
		if (app.getStatus() == ApplicationStatus.APPROVED) {
			return "AWAITING_ACTIVATION";
		}
		return "INACTIVE";
	}

	private String buildNextStepMessage(RestaurantApplication app) {
		if (app.getStatus() == ApplicationStatus.REMOVED) {
			return "Your restaurant partnership was terminated and removed from QuickBite by Admin.";
		}
		if (app.getUserId() != null) {
			return "Your restaurant account is ACTIVE. Sign in at /login using your registered email and chosen password.";
		}
		return switch (app.getStatus()) {
		case PENDING -> "Your application is pending review by QuickBite Admin. Operational access remains disabled until approved and activated.";
		case APPROVED -> "Approved! Check your email for the single-use activation link to set your password and activate your account.";
		case REJECTED -> "Your application was rejected. Review the reason below and resubmit with updated details.";
		case REMOVED -> "Your restaurant partnership was terminated and removed from QuickBite by Admin.";
		};
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static String normalizePhone(String phone) {
		String normalized = normalizePhoneOrNull(phone);
		if (normalized.length() < 7 || normalized.length() > 16) {
			throw new BadRequestException("Please enter a valid contact number (7 to 15 digits)");
		}
		return normalized;
	}

	private static String normalizePhoneOrNull(String phone) {
		if (phone == null) {
			return "";
		}
		String stripped = phone.trim().replaceAll("[\\s\\-()]", "");
		if (stripped.startsWith("+")) {
			return "+" + stripped.substring(1).replaceAll("[^0-9]", "");
		}
		return stripped.replaceAll("[^0-9]", "");
	}

	private static String normalizeBusinessId(String businessId) {
		return businessId.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
	}

	private static String sanitizeFileName(String name) {
		if (name == null || name.isBlank()) {
			return "document";
		}
		return name.trim().replaceAll("[^A-Za-z0-9._-]", "_");
	}

	private static String generateApplicationCode() {
		return "QB-APP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
	}

	private static String generateActivationToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	public static String sha256Hex(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
		}
	}

	private static boolean isNonBlank(String value) {
		return value != null && !value.trim().isEmpty();
	}

	private record ParsedDataUrl(String contentType, byte[] bytes) {
	}

	private record ValidatedDocument(String fileName, String contentType, Long sizeBytes, String dataUrl) {
	}

	public record DecodedDocument(String fileName, String contentType, byte[] bytes) {
	}
}

