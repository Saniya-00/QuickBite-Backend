package com.quickbite.orderservice.exception;

public class PaymentDeclinedException extends RuntimeException {

	public PaymentDeclinedException(String message) {
		super(message);
	}
}
