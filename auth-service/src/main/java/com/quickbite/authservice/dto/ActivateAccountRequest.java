package com.quickbite.authservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ActivateAccountRequest {

	@NotBlank(message = "Activation token is required")
	private String token;

	@NotBlank(message = "Registered email confirmation is required")
	@Email(message = "Please enter a valid email address")
	private String email;

	@NotBlank(message = "Password is required")
	@Pattern(
			regexp = "^(?=.*[A-Z])(?=.*[^A-Za-z0-9]).{6,}$",
			message = "Password must be at least 6 characters with at least one uppercase letter and one symbol")
	private String password;

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}
}

