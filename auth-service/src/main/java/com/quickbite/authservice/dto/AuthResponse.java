package com.quickbite.authservice.dto;

import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.Role;

public class AuthResponse {

	private String token;
	private String tokenType = "Bearer";
	private Long userId;
	private String email;
	private Role role;
	private ApprovalStatus approvalStatus;
	private Long restaurantId;
	private String fullName;
	private Boolean available;

	public AuthResponse() {
	}

	public AuthResponse(String token) {
		this.token = token;
	}

	public AuthResponse(String token, Long userId, String email, Role role) {
		this.token = token;
		this.userId = userId;
		this.email = email;
		this.role = role;
	}

	public AuthResponse(String token, Long userId, String email, Role role, ApprovalStatus approvalStatus,
			Long restaurantId, String fullName, Boolean available) {
		this.token = token;
		this.userId = userId;
		this.email = email;
		this.role = role;
		this.approvalStatus = approvalStatus;
		this.restaurantId = restaurantId;
		this.fullName = fullName;
		this.available = available;
	}

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public String getTokenType() {
		return tokenType;
	}

	public void setTokenType(String tokenType) {
		this.tokenType = tokenType;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Role getRole() {
		return role;
	}

	public void setRole(Role role) {
		this.role = role;
	}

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

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public Boolean getAvailable() {
		return available;
	}

	public void setAvailable(Boolean available) {
		this.available = available;
	}
}
