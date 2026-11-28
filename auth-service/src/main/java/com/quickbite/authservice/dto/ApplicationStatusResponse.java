package com.quickbite.authservice.dto;

import java.time.Instant;

import com.quickbite.authservice.entity.ApplicationStatus;

public class ApplicationStatusResponse {

	private String applicationCode;
	private String restaurantName;
	private String email;
	private ApplicationStatus status;
	private Boolean resubmitted;
	private Integer submissionCount;
	private String accountStatus;
	private String rejectionReason;
	private Instant submittedAt;
	private Instant decidedAt;
	private String nextStepMessage;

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

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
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

	public String getRejectionReason() {
		return rejectionReason;
	}

	public void setRejectionReason(String rejectionReason) {
		this.rejectionReason = rejectionReason;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}

	public void setSubmittedAt(Instant submittedAt) {
		this.submittedAt = submittedAt;
	}

	public Instant getDecidedAt() {
		return decidedAt;
	}

	public void setDecidedAt(Instant decidedAt) {
		this.decidedAt = decidedAt;
	}

	public String getNextStepMessage() {
		return nextStepMessage;
	}

	public void setNextStepMessage(String nextStepMessage) {
		this.nextStepMessage = nextStepMessage;
	}
}

