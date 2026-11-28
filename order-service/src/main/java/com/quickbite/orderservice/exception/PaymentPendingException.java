package com.quickbite.orderservice.exception;

public class PaymentPendingException extends RuntimeException {

	private final Long orderId;
	private final int retryAfterSeconds;

	public PaymentPendingException(String message) {
		this(message, null, 30);
	}

	public PaymentPendingException(String message, Long orderId) {
		this(message, orderId, 30);
	}

	public PaymentPendingException(String message, Long orderId, int retryAfterSeconds) {
		super(message);
		this.orderId = orderId;
		this.retryAfterSeconds = retryAfterSeconds;
	}

	public Long getOrderId() {
		return orderId;
	}

	public int getRetryAfterSeconds() {
		return retryAfterSeconds;
	}
}
