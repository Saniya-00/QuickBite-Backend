package com.quickbite.authservice.dto;

import java.time.Instant;
import java.util.List;

import com.quickbite.authservice.entity.ApplicationStatus;

public class RestaurantApplicationDetailResponse {

	private Long applicationId;
	private String applicationCode;
	private String restaurantName;
	private String ownerFullName;
	private String email;
	private String phone;
	private String address;
	private String city;
	private String postalCode;
	private String cuisineType;
	private String businessRegistrationId;
	private String foodLicenseNumber;
	private String description;
	private String logoDataUrl;
	private String logoFileName;
	private ApplicationStatus status;
	private Boolean resubmitted;
	private Integer submissionCount;
	private String rejectionReason;
	private String accountStatus;
	private Long userId;
	private Long restaurantId;
	private Long decidedByAdminId;
	private String decidedByAdminEmail;
	private Instant decidedAt;
	private Instant activationTokenExpiresAt;
	private Boolean activationTokenUsed;
	private String adminEmailDeliveryStatus;
	private String applicantEmailDeliveryStatus;
	private Instant createdAt;
	private Instant updatedAt;
	private List<DocumentUploadDto> documents;
	private List<AdminAuditLogResponse> auditLogs;

	public Long getApplicationId() {
		return applicationId;
	}

	public void setApplicationId(Long applicationId) {
		this.applicationId = applicationId;
	}

	public String getApplicationCode() {
		return applicationCode;
	}

	public void setApplicationCode(String applicationCode) {
		this.applicationCode = applicationCode;
	}

	public String getRestaurantName() {
		return restaurantName;
	}

	public void setRestaurantName(String restaurantName) {
		this.restaurantName = restaurantName;
	}

	public String getOwnerFullName() {
		return ownerFullName;
	}

	public void setOwnerFullName(String ownerFullName) {
		this.ownerFullName = ownerFullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(String postalCode) {
		this.postalCode = postalCode;
	}

	public String getCuisineType() {
		return cuisineType;
	}

	public void setCuisineType(String cuisineType) {
		this.cuisineType = cuisineType;
	}

	public String getBusinessRegistrationId() {
		return businessRegistrationId;
	}

	public void setBusinessRegistrationId(String businessRegistrationId) {
		this.businessRegistrationId = businessRegistrationId;
	}

	public String getFoodLicenseNumber() {
		return foodLicenseNumber;
	}

	public void setFoodLicenseNumber(String foodLicenseNumber) {
		this.foodLicenseNumber = foodLicenseNumber;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getLogoDataUrl() {
		return logoDataUrl;
	}

	public void setLogoDataUrl(String logoDataUrl) {
		this.logoDataUrl = logoDataUrl;
	}

	public String getLogoFileName() {
		return logoFileName;
	}

	public void setLogoFileName(String logoFileName) {
		this.logoFileName = logoFileName;
	}

	public ApplicationStatus getStatus() {
		return status;
	}

	public void setStatus(ApplicationStatus status) {
		this.status = status;
	}

	public Boolean getResubmitted() {
		return resubmitted;
	}

	public void setResubmitted(Boolean resubmitted) {
		this.resubmitted = resubmitted;
	}

	public Integer getSubmissionCount() {
		return submissionCount;
	}

	public void setSubmissionCount(Integer submissionCount) {
		this.submissionCount = submissionCount;
	}

	public String getRejectionReason() {
		return rejectionReason;
	}

	public void setRejectionReason(String rejectionReason) {
		this.rejectionReason = rejectionReason;
	}

	public String getAccountStatus() {
		return accountStatus;
	}

	public void setAccountStatus(String accountStatus) {
		this.accountStatus = accountStatus;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public Long getDecidedByAdminId() {
		return decidedByAdminId;
	}

	public void setDecidedByAdminId(Long decidedByAdminId) {
		this.decidedByAdminId = decidedByAdminId;
	}

	public String getDecidedByAdminEmail() {
		return decidedByAdminEmail;
	}

	public void setDecidedByAdminEmail(String decidedByAdminEmail) {
		this.decidedByAdminEmail = decidedByAdminEmail;
	}

	public Instant getDecidedAt() {
		return decidedAt;
	}

	public void setDecidedAt(Instant decidedAt) {
		this.decidedAt = decidedAt;
	}

	public Instant getActivationTokenExpiresAt() {
		return activationTokenExpiresAt;
	}

	public void setActivationTokenExpiresAt(Instant activationTokenExpiresAt) {
		this.activationTokenExpiresAt = activationTokenExpiresAt;
	}

	public Boolean getActivationTokenUsed() {
		return activationTokenUsed;
	}

	public void setActivationTokenUsed(Boolean activationTokenUsed) {
		this.activationTokenUsed = activationTokenUsed;
	}

	public String getAdminEmailDeliveryStatus() {
		return adminEmailDeliveryStatus;
	}

	public void setAdminEmailDeliveryStatus(String adminEmailDeliveryStatus) {
		this.adminEmailDeliveryStatus = adminEmailDeliveryStatus;
	}

	public String getApplicantEmailDeliveryStatus() {
		return applicantEmailDeliveryStatus;
	}

	public void setApplicantEmailDeliveryStatus(String applicantEmailDeliveryStatus) {
		this.applicantEmailDeliveryStatus = applicantEmailDeliveryStatus;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public List<DocumentUploadDto> getDocuments() {
		return documents;
	}

	public void setDocuments(List<DocumentUploadDto> documents) {
		this.documents = documents;
	}

	public List<AdminAuditLogResponse> getAuditLogs() {
		return auditLogs;
	}

	public void setAuditLogs(List<AdminAuditLogResponse> auditLogs) {
		this.auditLogs = auditLogs;
	}
}

