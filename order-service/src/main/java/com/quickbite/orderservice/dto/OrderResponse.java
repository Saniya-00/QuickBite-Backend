package com.quickbite.orderservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class OrderResponse {

	private Long orderId;
	private Long userId;
	private Long restaurantId;
	private BigDecimal totalAmount;
	private String status;
	private Long deliveryPartnerId;
	private String deliveryAddress;
	private String customerName;
	private String customerPhone;
	private String deliveryInstructions;
	private Instant assignedAt;
	private Instant pickedUpAt;
	private Instant deliveredAt;

	public OrderResponse() {
	}

	public OrderResponse(Long orderId, Long userId, Long restaurantId, BigDecimal totalAmount, String status) {
		this(orderId, userId, restaurantId, totalAmount, status, null);
	}

	public OrderResponse(Long orderId, Long userId, Long restaurantId, BigDecimal totalAmount, String status,
			Long deliveryPartnerId) {
		this.orderId = orderId;
		this.userId = userId;
		this.restaurantId = restaurantId;
		this.totalAmount = totalAmount;
		this.status = status;
		this.deliveryPartnerId = deliveryPartnerId;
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

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Long getDeliveryPartnerId() {
		return deliveryPartnerId;
	}

	public void setDeliveryPartnerId(Long deliveryPartnerId) {
		this.deliveryPartnerId = deliveryPartnerId;
	}

	public String getDeliveryAddress() {
		return deliveryAddress;
	}

	public void setDeliveryAddress(String deliveryAddress) {
		this.deliveryAddress = deliveryAddress;
	}

	public String getCustomerName() {
		return customerName;
	}

	public void setCustomerName(String customerName) {
		this.customerName = customerName;
	}

	public String getCustomerPhone() {
		return customerPhone;
	}

	public void setCustomerPhone(String customerPhone) {
		this.customerPhone = customerPhone;
	}

	public String getDeliveryInstructions() {
		return deliveryInstructions;
	}

	public void setDeliveryInstructions(String deliveryInstructions) {
		this.deliveryInstructions = deliveryInstructions;
	}

	public Instant getAssignedAt() {
		return assignedAt;
	}

	public void setAssignedAt(Instant assignedAt) {
		this.assignedAt = assignedAt;
	}

	public Instant getPickedUpAt() {
		return pickedUpAt;
	}

	public void setPickedUpAt(Instant pickedUpAt) {
		this.pickedUpAt = pickedUpAt;
	}

	public Instant getDeliveredAt() {
		return deliveredAt;
	}

	public void setDeliveredAt(Instant deliveredAt) {
		this.deliveredAt = deliveredAt;
	}
}
