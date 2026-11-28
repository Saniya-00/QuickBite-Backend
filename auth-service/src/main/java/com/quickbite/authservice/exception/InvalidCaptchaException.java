package com.quickbite.authservice.exception;

public class InvalidCaptchaException extends RuntimeException {

	public InvalidCaptchaException(String message) {
		super(message);
	}
}

