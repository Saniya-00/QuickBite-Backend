package com.quickbite.notificationservice.dto;

import com.quickbite.notificationservice.entity.NotificationType;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class NotificationRequest {

	private Long userId;
	private Long orderId;
	private Long restaurantId;

	@NotNull
	private NotificationType type;

	@NotBlank
	private String title;

	@NotBlank
	private String message;

	public NotificationRequest() {
	}

	@AssertTrue(message = "Either userId or restaurantId is required")
	public boolean isRecipientSpecified() {
		return userId != null || restaurantId != null;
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

	public NotificationType getType() {
		return type;
	}

	public void setType(NotificationType type) {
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
