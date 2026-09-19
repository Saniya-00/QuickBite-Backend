package com.quickbite.restaurantservice.dto;

public class OrderDecisionResponse {

	private Long orderId;
	private Long restaurantId;
	private String status;

	public OrderDecisionResponse() {
	}

	public OrderDecisionResponse(Long orderId, Long restaurantId, String status) {
		this.orderId = orderId;
		this.restaurantId = restaurantId;
		this.status = status;
	}

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}
}
