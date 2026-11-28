package com.quickbite.paymentservice.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.quickbite.paymentservice.dto.PaymentSuccessEvent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "payment_outbox", uniqueConstraints = @UniqueConstraint(
		name = "uk_payment_outbox_payment_id",
		columnNames = "payment_id"))
public class PaymentOutboxEvent {

	@Id
	@Column(name = "event_id", nullable = false, updatable = false)
	private String eventId;

	@Column(name = "payment_id", nullable = false)
	private Long paymentId;

	@Column(name = "order_id", nullable = false)
	private Long orderId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "restaurant_id")
	private Long restaurantId;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal amount;

	@Column(name = "occurred_at", nullable = false, updatable = false)
	private Instant occurredAt;

	@Column(name = "published_at")
	private Instant publishedAt;

	public PaymentOutboxEvent() {
	}

	public PaymentOutboxEvent(String eventId, Long paymentId, Long orderId, Long userId, Long restaurantId,
			BigDecimal amount, Instant occurredAt) {
		this.eventId = eventId;
		this.paymentId = paymentId;
		this.orderId = orderId;
		this.userId = userId;
		this.restaurantId = restaurantId;
		this.amount = amount;
		this.occurredAt = occurredAt;
	}

	public PaymentSuccessEvent toPaymentSuccessEvent() {
		return new PaymentSuccessEvent(eventId, paymentId, orderId, userId, restaurantId, amount, occurredAt);
	}

	public String getEventId() {
		return eventId;
	}

	public Long getPaymentId() {
		return paymentId;
	}

	public Long getOrderId() {
		return orderId;
	}

	public Long getUserId() {
		return userId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public void setPublishedAt(Instant publishedAt) {
		this.publishedAt = publishedAt;
	}
}
