package com.quickbite.notificationservice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.notificationservice.dto.NotificationRequest;
import com.quickbite.notificationservice.dto.NotificationResponse;
import com.quickbite.notificationservice.dto.PaymentSuccessEvent;
import com.quickbite.notificationservice.entity.Notification;
import com.quickbite.notificationservice.entity.NotificationType;
import com.quickbite.notificationservice.exception.ResourceNotFoundException;
import com.quickbite.notificationservice.repository.NotificationRepository;

@Service
public class NotificationService {

	private final NotificationRepository notificationRepository;

	public NotificationService(NotificationRepository notificationRepository) {
		this.notificationRepository = notificationRepository;
	}

	@Transactional
	public NotificationResponse create(NotificationRequest request) {
		Notification notification = new Notification(
				request.getUserId(),
				request.getOrderId(),
				request.getRestaurantId(),
				request.getType(),
				request.getTitle(),
				request.getMessage());
		return toNotificationResponse(notificationRepository.save(notification));
	}

	@Transactional
	public void processPaymentSuccess(PaymentSuccessEvent event) {
		if (event.getEventId() == null || event.getUserId() == null) {
			throw new IllegalArgumentException("Payment success event must include eventId and userId");
		}
		if (notificationRepository.findByEventId(event.getEventId()).isPresent()) {
			return;
		}

		Notification notification = new Notification(
				event.getUserId(),
				event.getOrderId(),
				event.getRestaurantId(),
				NotificationType.PAYMENT_SUCCESS,
				"Payment successful",
				"Payment for order " + event.getOrderId() + " was successful.");
		notification.setEventId(event.getEventId());
		notificationRepository.save(notification);
	}

	@Transactional(readOnly = true)
	public List<NotificationResponse> getByUser(Long userId) {
		return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
				.stream().map(this::toNotificationResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<NotificationResponse> getByRestaurant(Long restaurantId) {
		return notificationRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId)
				.stream().map(this::toNotificationResponse).toList();
	}

	@Transactional(readOnly = true)
	public long getUnreadCount(Long userId) {
		return notificationRepository.countByUserIdAndIsReadFalse(userId);
	}

	@Transactional
	public NotificationResponse markAsRead(Long id) {
		Notification notification = findNotification(id);
		notification.setRead(true);
		return toNotificationResponse(notificationRepository.save(notification));
	}

	@Transactional
	public void markAllAsRead(Long userId) {
		List<Notification> unreadNotifications = notificationRepository.findByUserIdAndIsReadFalse(userId);
		unreadNotifications.forEach(notification -> notification.setRead(true));
		notificationRepository.saveAll(unreadNotifications);
	}

	@Transactional
	public void delete(Long id) {
		notificationRepository.delete(findNotification(id));
	}

	private Notification findNotification(Long id) {
		return notificationRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
	}

	private NotificationResponse toNotificationResponse(Notification notification) {
		return new NotificationResponse(
				notification.getId(),
				notification.getUserId(),
				notification.getOrderId(),
				notification.getRestaurantId(),
				notification.getType(),
				notification.getTitle(),
				notification.getMessage(),
				notification.isRead(),
				notification.getCreatedAt());
	}
}
