package com.quickbite.paymentservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class PaymentSuccessEvent {

	private String eventId;
	private Long paymentId;
	private Long orderId;
	private Long userId;
	private Long restaurantId;
	private BigDecimal amount;
	private Instant occurredAt;

	public PaymentSuccessEvent() {
	}

	public PaymentSuccessEvent(String eventId, Long paymentId, Long orderId, Long userId, Long restaurantId,
			BigDecimal amount, Instant occurredAt) {
		this.eventId = eventId;
		this.paymentId = paymentId;
		this.orderId = orderId;
		this.userId = userId;
		this.restaurantId = restaurantId;
		this.amount = amount;
		this.occurredAt = occurredAt;
	}

	public String getEventId() {
		return eventId;
	}

	public void setEventId(String eventId) {
		this.eventId = eventId;
	}

	public Long getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(Long paymentId) {
		this.paymentId = paymentId;
	}

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}

	public void setOccurredAt(Instant occurredAt) {
		this.occurredAt = occurredAt;
	}
}
