package com.quickbite.authservice.exception;

public class InvalidRegistrationRoleException extends ForbiddenOperationException {

	public InvalidRegistrationRoleException(String message) {
		super(message);
	}
}
