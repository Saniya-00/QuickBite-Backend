package com.quickbite.authservice.exception;

public class ConflictException extends RuntimeException {

	private final String code;
	private final String applicationCode;
	private final String applicationStatus;

	public ConflictException(String message, String code, String applicationCode, String applicationStatus) {
		super(message);
		this.code = code;
		this.applicationCode = applicationCode;
		this.applicationStatus = applicationStatus;
	}

	public String getCode() {
		return code;
	}

	public String getApplicationCode() {
		return applicationCode;
	}

	public String getApplicationStatus() {
		return applicationStatus;
	}
}

