package com.quickbite.authservice.dto;

import com.quickbite.authservice.entity.ApprovalStatus;

import jakarta.validation.constraints.NotNull;

public class ApprovalUpdateRequest {

	@NotNull
	private ApprovalStatus approvalStatus;

	private Long restaurantId;

	public ApprovalStatus getApprovalStatus() {
		return approvalStatus;
	}

	public void setApprovalStatus(ApprovalStatus approvalStatus) {
		this.approvalStatus = approvalStatus;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}
}

