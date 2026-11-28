package com.quickbite.authservice.dto;

import java.time.Instant;

import com.quickbite.authservice.entity.ApplicationStatus;

public class RestaurantApplicationSummaryResponse {

	private Long applicationId;
	private String applicationCode;
	private String restaurantName;
	private String ownerFullName;
	private String email;
	private String phone;
	private String city;
	private String cuisineType;
	private ApplicationStatus status;
	private Boolean resubmitted;
	private Integer submissionCount;
	private String accountStatus;
	private Long restaurantId;
	private Instant createdAt;
	private Instant decidedAt;
	private String adminEmailDeliveryStatus;
	private String applicantEmailDeliveryStatus;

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

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getCuisineType() {
		return cuisineType;
	}

	public void setCuisineType(String cuisineType) {
		this.cuisineType = cuisineType;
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

	public String getAccountStatus() {
		return accountStatus;
	}

	public void setAccountStatus(String accountStatus) {
		this.accountStatus = accountStatus;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getDecidedAt() {
		return decidedAt;
	}

	public void setDecidedAt(Instant decidedAt) {
		this.decidedAt = decidedAt;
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
}

