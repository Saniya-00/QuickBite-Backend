package com.quickbite.notificationservice.dto;

import java.time.LocalDateTime;

import com.quickbite.notificationservice.entity.NotificationType;

public class NotificationResponse {

	private Long id;
	private Long userId;
	private Long orderId;
	private Long restaurantId;
	private NotificationType type;
	private String title;
	private String message;
	private boolean isRead;
	private LocalDateTime createdAt;

	public NotificationResponse() {
	}

	public NotificationResponse(Long id, Long userId, Long orderId, Long restaurantId, NotificationType type,
			String title, String message, boolean isRead, LocalDateTime createdAt) {
		this.id = id;
		this.userId = userId;
		this.orderId = orderId;
		this.restaurantId = restaurantId;
		this.type = type;
		this.title = title;
		this.message = message;
		this.isRead = isRead;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public boolean isRead() {
		return isRead;
	}

	public void setRead(boolean read) {
		isRead = read;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
