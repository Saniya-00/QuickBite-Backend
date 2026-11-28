package com.quickbite.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.quickbite.orderservice.client.NotificationClient;
import com.quickbite.orderservice.dto.NotificationRequest;

import feign.FeignException;

@Service
public class NotificationDispatchService {

	private static final Logger LOGGER = LoggerFactory.getLogger(NotificationDispatchService.class);

	private final NotificationClient notificationClient;

	public NotificationDispatchService(NotificationClient notificationClient) {
		this.notificationClient = notificationClient;
	}

	@Async("notificationExecutor")
	public void dispatch(NotificationRequest request, String type, Long orderId) {
		try {
			notificationClient.createNotification(request);
		} catch (FeignException ex) {
			LOGGER.warn("Failed to send {} notification for order {}", type, orderId, ex);
		}
	}
}
