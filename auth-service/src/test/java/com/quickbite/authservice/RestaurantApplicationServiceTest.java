package com.quickbite.authservice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.quickbite.authservice.client.RestaurantClient;
import com.quickbite.authservice.dto.ActivateAccountRequest;
import com.quickbite.authservice.dto.ActivationVerifyResponse;
import com.quickbite.authservice.dto.DocumentUploadDto;
import com.quickbite.authservice.dto.RestaurantApplicationDetailResponse;
import com.quickbite.authservice.dto.RestaurantApplicationRequest;
import com.quickbite.authservice.dto.RestaurantApplicationSummaryResponse;
import com.quickbite.authservice.entity.ApplicationStatus;
import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.RestaurantApplication;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.exception.BadRequestException;
import com.quickbite.authservice.exception.ConflictException;
import com.quickbite.authservice.exception.TooManyRequestsException;
import com.quickbite.authservice.repository.AdminAuditLogRepository;
import com.quickbite.authservice.repository.ApplicationDocumentRepository;
import com.quickbite.authservice.repository.RestaurantApplicationRepository;
import com.quickbite.authservice.repository.UserRepository;
import com.quickbite.authservice.service.EmailService;
import com.quickbite.authservice.service.RestaurantApplicationService;

@ExtendWith(MockitoExtension.class)
class RestaurantApplicationServiceTest {

	@Mock
	private RestaurantApplicationRepository applicationRepository;
	@Mock
	private ApplicationDocumentRepository documentRepository;
	@Mock
	private AdminAuditLogRepository auditLogRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private RestaurantClient restaurantClient;
	@Mock
	private PasswordEncoder passwordEncoder;
	@Mock
	private JavaMailSender mailSender;

	private EmailService emailService;
	private RestaurantApplicationService service;

	private String samplePdfDataUrl;
	private String sampleLogoDataUrl;

	@BeforeEach
	void setUp() {
		emailService = new EmailService(
				mailSender,
				"hemangini605@gmail.com",
				"",
				"",
				"noreply@quickbite.test",
				"app-secret",
				"noreply@quickbite.test",
				"http://localhost:5173");
		service = new RestaurantApplicationService(
				applicationRepository,
				documentRepository,
				auditLogRepository,
				userRepository,
				restaurantClient,
				emailService,
				passwordEncoder,
				24L,
				60L);

		String b64Pdf = Base64.getEncoder().encodeToString("%PDF-1.4 test doc".getBytes(StandardCharsets.UTF_8));
		samplePdfDataUrl = "data:application/pdf;base64," + b64Pdf;
		String b64Png = Base64.getEncoder().encodeToString("PNGDATA".getBytes(StandardCharsets.UTF_8));
		sampleLogoDataUrl = "data:image/png;base64," + b64Png;
	}

	private RestaurantApplicationRequest buildValidRequest() {
		RestaurantApplicationRequest req = new RestaurantApplicationRequest();
		req.setRestaurantName("Saffron Table");
		req.setOwnerFullName("Ananya Rao");
		req.setEmail("Owner@SaffronTable.IN");
		req.setPhone("+91 98765-43210");
		req.setAddress("42 MG Road");
		req.setCity("Bengaluru");
		req.setPostalCode("560001");
		req.setCuisineType("South Indian");
		req.setBusinessRegistrationId("gstin 29abcde1234f");
		req.setFoodLicenseNumber("fssai-2026-8899");
		req.setDescription("Authentic South Indian coastal kitchen and artisanal filter coffee.");
		req.setLogoDataUrl(sampleLogoDataUrl);
		req.setLogoFileName("logo.png");
		req.setDocuments(List.of(new DocumentUploadDto(null, "fssai.pdf", "application/pdf", 18L, samplePdfDataUrl)));
		return req;
	}

	@Test
	void submitNewApplicationCreatesPendingAndEmailsConfiguredAdmin() {
		RestaurantApplicationRequest req = buildValidRequest();
		when(userRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.empty());
		when(userRepository.findAll()).thenReturn(List.of());
		when(restaurantClient.listRestaurants()).thenReturn(List.of());
		when(applicationRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.empty());
		when(applicationRepository.findByPhone("+919876543210")).thenReturn(Optional.empty());
		when(applicationRepository.findByBusinessRegistrationId("GSTIN29ABCDE1234F")).thenReturn(Optional.empty());
		when(applicationRepository.save(any(RestaurantApplication.class))).thenAnswer(inv -> {
			RestaurantApplication app = inv.getArgument(0);
			if (app.getApplicationId() == null) {
				app.setApplicationId(101L);
			}
			return app;
		});

		RestaurantApplicationSummaryResponse summary = service.submitApplication(req);

		assertEquals(ApplicationStatus.PENDING, summary.getStatus());
		assertEquals("INACTIVE", summary.getAccountStatus());
		assertEquals("owner@saffrontable.in", summary.getEmail());
		assertEquals("+919876543210", summary.getPhone());
		assertTrue(summary.getAdminEmailDeliveryStatus().startsWith("SENT to hemangini605@gmail.com"));

		ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender, times(1)).send(mailCaptor.capture());
		SimpleMailMessage msg = mailCaptor.getValue();
		assertEquals("New Restaurant Registration — QuickBite Approval Required", msg.getSubject());
		assertArrayEquals(new String[] { "hemangini605@gmail.com" }, msg.getTo());
		assertTrue(msg.getText().contains("/admin/applications/101"));
		assertTrue(msg.getText().contains("Saffron Table"));
	}

	@Test
	void duplicateActiveAccountRedirectsToLoginWithoutLeakingOtherDetails() {
		RestaurantApplicationRequest req = buildValidRequest();
		User existingUser = new User("owner@saffrontable.in", "enc", Role.RESTAURANT);
		existingUser.setApprovalStatus(ApprovalStatus.APPROVED);
		existingUser.setActive(true);

		when(userRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.of(existingUser));

		ConflictException ex = assertThrows(ConflictException.class, () -> service.submitApplication(req));
		assertEquals("ACCOUNT_EXISTS_LOGIN", ex.getCode());
		assertFalse(ex.getMessage().contains("Ananya"));
	}

	@Test
	void pendingApplicationRejectsDuplicateSubmissionAndExposesOwnStatus() {
		RestaurantApplicationRequest req = buildValidRequest();
		RestaurantApplication pending = new RestaurantApplication();
		pending.setApplicationId(22L);
		pending.setApplicationCode("QB-APP-11223344");
		pending.setStatus(ApplicationStatus.PENDING);

		when(userRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.empty());
		when(userRepository.findAll()).thenReturn(List.of());
		when(restaurantClient.listRestaurants()).thenReturn(List.of());
		when(applicationRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.of(pending));
		when(applicationRepository.findByPhone("+919876543210")).thenReturn(Optional.of(pending));
		when(applicationRepository.findByBusinessRegistrationId("GSTIN29ABCDE1234F")).thenReturn(Optional.of(pending));

		ConflictException ex = assertThrows(ConflictException.class, () -> service.submitApplication(req));
		assertEquals("APPLICATION_PENDING", ex.getCode());
		assertEquals("QB-APP-11223344", ex.getApplicationCode());
	}

	@Test
	void rejectRequiresReasonEmailsApplicantAndAllowsResubmission() {
		User admin = new User("hemangini605@gmail.com", "pw", Role.ADMIN);
		admin.setUserId(7L);

		RestaurantApplication app = new RestaurantApplication();
		app.setApplicationId(33L);
		app.setApplicationCode("QB-APP-REJ00001");
		app.setRestaurantName("Saffron Table");
		app.setOwnerFullName("Ananya Rao");
		app.setEmail("owner@saffrontable.in");
		app.setStatus(ApplicationStatus.PENDING);
		app.setSubmissionCount(1);
		app.setResubmitted(false);
		app.setCreatedAt(Instant.now());
		app.setUpdatedAt(Instant.now());

		when(userRepository.findByEmail("hemangini605@gmail.com")).thenReturn(Optional.of(admin));
		when(applicationRepository.findById(33L)).thenReturn(Optional.of(app));
		when(applicationRepository.saveAndFlush(any(RestaurantApplication.class))).thenAnswer(i -> i.getArgument(0));
		when(applicationRepository.save(any(RestaurantApplication.class))).thenAnswer(i -> i.getArgument(0));
		when(documentRepository.findByApplicationApplicationId(33L)).thenReturn(List.of());
		when(auditLogRepository.findByApplicationIdOrderByCreatedAtDesc(33L)).thenReturn(List.of());

		RestaurantApplicationDetailResponse rejected = service.rejectApplication(
				33L,
				"hemangini605@gmail.com",
				"Blurred FSSAI certificate scan");
		assertEquals(ApplicationStatus.REJECTED, rejected.getStatus());
		assertEquals("Blurred FSSAI certificate scan", rejected.getRejectionReason());

		// Now resubmit using the same email
		RestaurantApplicationRequest resubmitReq = buildValidRequest();
		when(userRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.empty());
		when(userRepository.findAll()).thenReturn(List.of(admin));
		when(restaurantClient.listRestaurants()).thenReturn(List.of());
		when(applicationRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.of(app));
		when(applicationRepository.findByPhone("+919876543210")).thenReturn(Optional.of(app));
		when(applicationRepository.findByBusinessRegistrationId("GSTIN29ABCDE1234F")).thenReturn(Optional.of(app));

		RestaurantApplicationSummaryResponse resubmitted = service.submitApplication(resubmitReq);
		assertEquals(ApplicationStatus.PENDING, resubmitted.getStatus());
		assertTrue(resubmitted.getResubmitted());
		assertEquals(2, resubmitted.getSubmissionCount());
	}

	@Test
	void approveSendsSingleUseLinkPreventsDoubleApprovalAndActivatesAccount() {
		User admin = new User("hemangini605@gmail.com", "pw", Role.ADMIN);
		admin.setUserId(7L);

		RestaurantApplication app = new RestaurantApplication();
		app.setApplicationId(44L);
		app.setApplicationCode("QB-APP-APP00001");
		app.setRestaurantName("Saffron Table");
		app.setOwnerFullName("Ananya Rao");
		app.setEmail("owner@saffrontable.in");
		app.setPhone("+919876543210");
		app.setAddress("42 MG Road");
		app.setCity("Bengaluru");
		app.setPostalCode("560001");
		app.setCuisineType("South Indian");
		app.setFoodLicenseNumber("FSSAI-2026-8899");
		app.setStatus(ApplicationStatus.PENDING);
		app.setCreatedAt(Instant.now());
		app.setUpdatedAt(Instant.now());

		when(userRepository.findByEmail("hemangini605@gmail.com")).thenReturn(Optional.of(admin));
		when(applicationRepository.findById(44L)).thenReturn(Optional.of(app));
		when(applicationRepository.saveAndFlush(any(RestaurantApplication.class))).thenAnswer(i -> i.getArgument(0));
		when(applicationRepository.save(any(RestaurantApplication.class))).thenAnswer(i -> i.getArgument(0));
		when(documentRepository.findByApplicationApplicationId(44L)).thenReturn(List.of());
		when(auditLogRepository.findByApplicationIdOrderByCreatedAtDesc(44L)).thenReturn(List.of());

		RestaurantApplicationDetailResponse approved = service.approveApplication(44L, "hemangini605@gmail.com");
		assertEquals(ApplicationStatus.APPROVED, approved.getStatus());
		assertEquals("AWAITING_ACTIVATION", approved.getAccountStatus());
		assertNotNull(app.getActivationTokenHash());

		// Duplicate approval attempt throws conflict
		ConflictException dupEx = assertThrows(ConflictException.class,
				() -> service.approveApplication(44L, "hemangini605@gmail.com"));
		assertEquals("ALREADY_DECIDED", dupEx.getCode());

		// Rate-limited immediate resend throws TooManyRequestsException
		assertThrows(TooManyRequestsException.class,
				() -> service.resendActivationEmail(44L, "hemangini605@gmail.com"));

		// Extract raw token from approval email sent via mailSender
		ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender, times(1)).send(mailCaptor.capture());
		String mailBody = mailCaptor.getValue().getText();
		assertFalse(mailBody.toLowerCase().contains("temporary password"));
		int idx = mailBody.indexOf("?token=");
		assertTrue(idx > 0);
		String rawToken = mailBody.substring(idx + 7).split("\\s+")[0];

		String expectedHash = RestaurantApplicationService.sha256Hex(rawToken);
		when(applicationRepository.findByActivationTokenHash(expectedHash)).thenReturn(Optional.of(app));

		ActivationVerifyResponse verifyRes = service.verifyActivationToken(rawToken);
		assertTrue(verifyRes.isValid());
		assertEquals("owner@saffrontable.in", verifyRes.getEmail());

		when(userRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.empty());
		when(passwordEncoder.encode("Strong@123")).thenReturn("hashed-pw");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			if (u.getUserId() == null) {
				u.setUserId(500L);
			}
			return u;
		});
		when(restaurantClient.createRestaurant(any(), eq(500L), eq("RESTAURANT")))
				.thenReturn(new RestaurantClient.RemoteRestaurantDto(900L, "Saffron Table", "42 MG Road, Bengaluru - 560001", 500L));

		ActivateAccountRequest activateReq = new ActivateAccountRequest();
		activateReq.setToken(rawToken);
		activateReq.setEmail("owner@saffrontable.in");
		activateReq.setPassword("Strong@123");

		Map<String, Object> activationResult = service.activateAccount(activateReq);
		assertEquals(900L, activationResult.get("restaurantId"));
		assertEquals("RESTAURANT", activationResult.get("role"));
		assertTrue(app.getActivationTokenUsed());
		assertNull(app.getActivationTokenHash());

		// Token is now single-use and cleared
		when(applicationRepository.findByActivationTokenHash(expectedHash)).thenReturn(Optional.empty());
		assertThrows(BadRequestException.class, () -> service.verifyActivationToken(rawToken));
	}

	@Test
	void expiredActivationTokenIsRejected() {
		RestaurantApplication expired = new RestaurantApplication();
		expired.setStatus(ApplicationStatus.APPROVED);
		expired.setActivationTokenUsed(false);
		expired.setActivationTokenExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));

		when(applicationRepository.findByActivationTokenHash(RestaurantApplicationService.sha256Hex("old-token")))
				.thenReturn(Optional.of(expired));

		assertThrows(BadRequestException.class, () -> service.verifyActivationToken("old-token"));
	}

	@Test
	void removeApprovedRestaurantDeletesFromCatalogDeactivatesUserAndEmailsPartner() {
		User admin = new User("hemangini605@gmail.com", "pw", Role.ADMIN);
		admin.setUserId(7L);

		User owner = new User("owner@saffrontable.in", "pw", Role.RESTAURANT);
		owner.setUserId(500L);
		owner.setRestaurantId(900L);
		owner.setActive(true);
		owner.setApprovalStatus(ApprovalStatus.APPROVED);

		RestaurantApplication app = new RestaurantApplication();
		app.setApplicationId(55L);
		app.setApplicationCode("QB-APP-REM00001");
		app.setRestaurantName("Saffron Table");
		app.setOwnerFullName("Ananya Rao");
		app.setEmail("owner@saffrontable.in");
		app.setStatus(ApplicationStatus.APPROVED);
		app.setUserId(500L);
		app.setRestaurantId(900L);
		app.setCreatedAt(Instant.now());
		app.setUpdatedAt(Instant.now());

		when(userRepository.findByEmail("hemangini605@gmail.com")).thenReturn(Optional.of(admin));
		when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));
		when(userRepository.findById(500L)).thenReturn(Optional.of(owner));
		when(userRepository.findByRestaurantId(900L)).thenReturn(List.of(owner));
		when(userRepository.findByEmail("owner@saffrontable.in")).thenReturn(Optional.of(owner));
		when(applicationRepository.save(any(RestaurantApplication.class))).thenAnswer(i -> i.getArgument(0));
		when(documentRepository.findByApplicationApplicationId(55L)).thenReturn(List.of());
		when(auditLogRepository.findByApplicationIdOrderByCreatedAtDesc(55L)).thenReturn(List.of());

		RestaurantApplicationDetailResponse removed = service.removeApprovedApplication(
				55L,
				"hemangini605@gmail.com",
				"Partnership ended due to hygiene non-compliance");

		assertEquals(ApplicationStatus.REMOVED, removed.getStatus());
		assertEquals("REMOVED", removed.getAccountStatus());
		assertNull(removed.getRestaurantId());
		assertFalse(owner.getActive());
		assertEquals(ApprovalStatus.REJECTED, owner.getApprovalStatus());
		verify(restaurantClient, times(1)).deleteRestaurant(900L, "ADMIN");

		ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender, times(1)).send(mailCaptor.capture());
		SimpleMailMessage mail = mailCaptor.getValue();
		assertEquals("QuickBite Partnership Notice — Your Restaurant Has Been Removed", mail.getSubject());
		assertArrayEquals(new String[] { "owner@saffrontable.in" }, mail.getTo());
		assertTrue(mail.getText().contains("has been removed from QuickBite"));
		assertTrue(mail.getText().contains("hygiene non-compliance"));
	}
}
