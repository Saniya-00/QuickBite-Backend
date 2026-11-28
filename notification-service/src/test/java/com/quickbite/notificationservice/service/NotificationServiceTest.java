package com.quickbite.notificationservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.quickbite.notificationservice.dto.NotificationRequest;
import com.quickbite.notificationservice.dto.NotificationResponse;
import com.quickbite.notificationservice.dto.PaymentSuccessEvent;
import com.quickbite.notificationservice.entity.Notification;
import com.quickbite.notificationservice.entity.NotificationType;
import com.quickbite.notificationservice.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

	@Mock
	private NotificationRepository notificationRepository;

	@InjectMocks
	private NotificationService notificationService;

	@Test
	void createReturnsResponseWithoutExposingEntity() {
		NotificationRequest request = new NotificationRequest();
		request.setUserId(42L);
		request.setOrderId(1001L);
		request.setType(NotificationType.ORDER_PLACED);
		request.setTitle("Order placed");
		request.setMessage("Your order has been placed.");
		when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
			Notification notification = invocation.getArgument(0);
			notification.setId(7L);
			notification.setCreatedAt(LocalDateTime.now());
			return notification;
		});

		NotificationResponse response = notificationService.create(request);

		assertEquals(7L, response.getId());
		assertEquals(42L, response.getUserId());
		assertEquals(NotificationType.ORDER_PLACED, response.getType());
		assertTrue(!response.isRead());
	}

	@Test
	void markAsReadPersistsReadState() {
		Notification notification = new Notification(42L, 1001L, null, NotificationType.ORDER_PLACED,
				"Order placed", "Your order has been placed.");
		notification.setId(7L);
		when(notificationRepository.findById(7L)).thenReturn(Optional.of(notification));
		when(notificationRepository.save(notification)).thenReturn(notification);

		NotificationResponse response = notificationService.markAsRead(7L);

		assertTrue(response.isRead());
		verify(notificationRepository).save(notification);
	}

	@Test
	void duplicatePaymentEventDoesNotCreateAnotherNotification() {
		PaymentSuccessEvent event = new PaymentSuccessEvent();
		event.setEventId("payment-event-7");
		event.setOrderId(1001L);
		event.setUserId(42L);
		event.setRestaurantId(9L);
		when(notificationRepository.findByEventId("payment-event-7"))
				.thenReturn(Optional.empty(), Optional.of(new Notification()));

		notificationService.processPaymentSuccess(event);

		verify(notificationRepository).save(any(Notification.class));
		notificationService.processPaymentSuccess(event);

		verify(notificationRepository, org.mockito.Mockito.times(1)).save(any(Notification.class));
	}
}
