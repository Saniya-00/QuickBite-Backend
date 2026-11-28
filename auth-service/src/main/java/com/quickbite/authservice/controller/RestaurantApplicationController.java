package com.quickbite.authservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.authservice.dto.ActivateAccountRequest;
import com.quickbite.authservice.dto.ActivationVerifyResponse;
import com.quickbite.authservice.dto.AdminAuditLogResponse;
import com.quickbite.authservice.dto.ApplicationStatusResponse;
import com.quickbite.authservice.dto.RejectApplicationRequest;
import com.quickbite.authservice.dto.RestaurantApplicationDetailResponse;
import com.quickbite.authservice.dto.RestaurantApplicationRequest;
import com.quickbite.authservice.dto.RestaurantApplicationSummaryResponse;
import com.quickbite.authservice.service.RestaurantApplicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class RestaurantApplicationController {

	private final RestaurantApplicationService applicationService;

	public RestaurantApplicationController(RestaurantApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@PostMapping("/restaurant-applications")
	public ResponseEntity<RestaurantApplicationSummaryResponse> submitApplication(
			@Valid @RequestBody RestaurantApplicationRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.submitApplication(request));
	}

	@GetMapping("/restaurant-applications/status")
	public ResponseEntity<ApplicationStatusResponse> checkStatus(
			@RequestParam String applicationCode,
			@RequestParam String email) {
		return ResponseEntity.ok(applicationService.checkApplicationStatus(applicationCode, email));
	}

	@GetMapping("/restaurant-applications")
	public ResponseEntity<List<RestaurantApplicationSummaryResponse>> listApplications(
			@RequestParam(defaultValue = "ALL") String filter) {
		return ResponseEntity.ok(applicationService.listApplications(filter));
	}

	@GetMapping("/restaurant-applications/{applicationId}")
	public ResponseEntity<RestaurantApplicationDetailResponse> getApplicationDetail(
			@PathVariable Long applicationId) {
		return ResponseEntity.ok(applicationService.getApplicationDetail(applicationId));
	}

	@GetMapping("/restaurant-applications/{applicationId}/documents/{documentId}")
	public ResponseEntity<byte[]> downloadDocument(
			@PathVariable Long applicationId,
			@PathVariable Long documentId) {
		RestaurantApplicationService.DecodedDocument doc = applicationService.downloadDocument(applicationId, documentId);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType(doc.contentType()));
		headers.setContentDisposition(ContentDisposition.inline().filename(doc.fileName()).build());
		return new ResponseEntity<>(doc.bytes(), headers, HttpStatus.OK);
	}

	@PostMapping("/restaurant-applications/{applicationId}/approve")
	public ResponseEntity<RestaurantApplicationDetailResponse> approveApplication(
			@PathVariable Long applicationId,
			Authentication authentication) {
		return ResponseEntity.ok(applicationService.approveApplication(applicationId, authentication.getName()));
	}

	@PostMapping("/restaurant-applications/{applicationId}/reject")
	public ResponseEntity<RestaurantApplicationDetailResponse> rejectApplication(
			@PathVariable Long applicationId,
			Authentication authentication,
			@Valid @RequestBody RejectApplicationRequest request) {
		return ResponseEntity.ok(
				applicationService.rejectApplication(applicationId, authentication.getName(), request.getReason()));
	}

	@PostMapping("/restaurant-applications/{applicationId}/resend-activation")
	public ResponseEntity<RestaurantApplicationDetailResponse> resendActivation(
			@PathVariable Long applicationId,
			Authentication authentication) {
		return ResponseEntity.ok(
				applicationService.resendActivationEmail(applicationId, authentication.getName()));
	}

	@PostMapping("/restaurant-applications/{applicationId}/remove")
	public ResponseEntity<RestaurantApplicationDetailResponse> removeApprovedApplication(
			@PathVariable Long applicationId,
			Authentication authentication,
			@Valid @RequestBody RejectApplicationRequest request) {
		return ResponseEntity.ok(
				applicationService.removeApprovedApplication(applicationId, authentication.getName(), request.getReason()));
	}

	@PostMapping("/restaurants/{restaurantId}/remove")
	public ResponseEntity<Map<String, Object>> removeRestaurantById(
			@PathVariable Long restaurantId,
			Authentication authentication,
			@Valid @RequestBody RejectApplicationRequest request) {
		return ResponseEntity.ok(
				applicationService.removeRestaurantById(restaurantId, authentication.getName(), request.getReason()));
	}

	@GetMapping("/activate/verify")
	public ResponseEntity<ActivationVerifyResponse> verifyActivationToken(@RequestParam String token) {
		return ResponseEntity.ok(applicationService.verifyActivationToken(token));
	}

	@PostMapping("/activate")
	public ResponseEntity<Map<String, Object>> activateAccount(@Valid @RequestBody ActivateAccountRequest request) {
		return ResponseEntity.ok(applicationService.activateAccount(request));
	}

	@GetMapping("/audit-logs")
	public ResponseEntity<List<AdminAuditLogResponse>> listAuditLogs() {
		return ResponseEntity.ok(applicationService.listAllAuditLogs());
	}
}

