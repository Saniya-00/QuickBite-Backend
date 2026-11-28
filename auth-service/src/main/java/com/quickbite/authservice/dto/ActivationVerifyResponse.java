package com.quickbite.authservice.dto;

import java.time.Instant;

public class ActivationVerifyResponse {

	private boolean valid;
	private String applicationCode;
	private String restaurantName;
	private String ownerFullName;
	private String email;
	private Instant expiresAt;

	public ActivationVerifyResponse(
			boolean valid,
			String applicationCode,
			String restaurantName,
			String ownerFullName,
			String email,
			Instant expiresAt) {
		this.valid = valid;
		this.applicationCode = applicationCode;
		this.restaurantName = restaurantName;
		this.ownerFullName = ownerFullName;
		this.email = email;
		this.expiresAt = expiresAt;
	}

	public boolean isValid() {
		return valid;
	}

	public String getApplicationCode() {
		return applicationCode;
	}

	public String getRestaurantName() {
		return restaurantName;
	}

	public String getOwnerFullName() {
		return ownerFullName;
	}

	public String getEmail() {
		return email;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}
}

