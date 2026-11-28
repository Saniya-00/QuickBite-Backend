package com.quickbite.orderservice.dto;

public class NotificationRequest {

	private Long userId;
	private Long orderId;
	private Long restaurantId;
	private String type;
	private String title;
	private String message;

	public NotificationRequest() {
	}

	public NotificationRequest(Long userId, Long orderId, Long restaurantId, String type, String title,
			String message) {
		this.userId = userId;
		this.orderId = orderId;
		this.restaurantId = restaurantId;
		this.type = type;
		this.title = title;
		this.message = message;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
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

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}
}
