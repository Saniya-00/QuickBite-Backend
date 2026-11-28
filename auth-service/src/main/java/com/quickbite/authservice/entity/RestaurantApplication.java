package com.quickbite.authservice.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "restaurant_applications")
public class RestaurantApplication {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "application_id")
	private Long applicationId;

	@Column(name = "application_code", nullable = false, unique = true)
	private String applicationCode;

	@Column(name = "restaurant_name", nullable = false)
	private String restaurantName;

	@Column(name = "owner_full_name", nullable = false)
	private String ownerFullName;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false)
	private String phone;

	@Column(nullable = false)
	private String address;

	@Column(nullable = false)
	private String city;

	@Column(name = "postal_code", nullable = false)
	private String postalCode;

	@Column(name = "cuisine_type", nullable = false)
	private String cuisineType;

	@Column(name = "business_registration_id", nullable = false)
	private String businessRegistrationId;

	@Column(name = "food_license_number", nullable = false)
	private String foodLicenseNumber;

	@Column(nullable = false, columnDefinition = "text")
	private String description;

	@Column(name = "logo_data_url", columnDefinition = "text")
	private String logoDataUrl;

	@Column(name = "logo_file_name")
	private String logoFileName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ApplicationStatus status = ApplicationStatus.PENDING;

	@Column(nullable = false)
	private Boolean resubmitted = false;

	@Column(name = "submission_count", nullable = false)
	private Integer submissionCount = 1;

	@Column(name = "rejection_reason", columnDefinition = "text")
	private String rejectionReason;

	@Column(name = "activation_token_hash")
	private String activationTokenHash;

	@Column(name = "activation_token_expires_at")
	private Instant activationTokenExpiresAt;

	@Column(name = "activation_token_used", nullable = false)
	private Boolean activationTokenUsed = false;

	@Column(name = "last_activation_email_sent_at")
	private Instant lastActivationEmailSentAt;

	@Column(name = "admin_email_delivery_status", columnDefinition = "text")
	private String adminEmailDeliveryStatus;

	@Column(name = "applicant_email_delivery_status", columnDefinition = "text")
	private String applicantEmailDeliveryStatus;

	@Column(name = "user_id")
	private Long userId;

	@Column(name = "restaurant_id")
	private Long restaurantId;

	@Column(name = "decided_by_admin_id")
	private Long decidedByAdminId;

	@Column(name = "decided_by_admin_email")
	private String decidedByAdminEmail;

	@Column(name = "decided_at")
	private Instant decidedAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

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

	public String getActivationTokenHash() {
		return activationTokenHash;
	}

	public void setActivationTokenHash(String activationTokenHash) {
		this.activationTokenHash = activationTokenHash;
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

	public Instant getLastActivationEmailSentAt() {
		return lastActivationEmailSentAt;
	}

	public void setLastActivationEmailSentAt(Instant lastActivationEmailSentAt) {
		this.lastActivationEmailSentAt = lastActivationEmailSentAt;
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

	public Long getVersion() {
		return version;
	}

	public void setVersion(Long version) {
		this.version = version;
	}
}

