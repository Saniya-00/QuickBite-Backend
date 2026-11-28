package com.quickbite.orderservice.dto;

import java.math.BigDecimal;

public class PaymentRequest {

	private Long orderId;
	private BigDecimal amount;
	private Long userId;
	private Long restaurantId;

	public PaymentRequest() {
	}

	public PaymentRequest(Long orderId, BigDecimal amount) {
		this(orderId, amount, null, null);
	}

	public PaymentRequest(Long orderId, BigDecimal amount, Long userId, Long restaurantId) {
		this.orderId = orderId;
		this.amount = amount;
		this.userId = userId;
		this.restaurantId = restaurantId;
	}

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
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
}