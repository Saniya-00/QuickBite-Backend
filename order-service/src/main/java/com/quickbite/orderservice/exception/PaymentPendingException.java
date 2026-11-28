package com.quickbite.orderservice.exception;

public class PaymentPendingException extends RuntimeException {

	public PaymentPendingException(String message) {
		super(message);
	}
}
