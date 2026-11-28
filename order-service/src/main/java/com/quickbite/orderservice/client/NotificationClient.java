package com.quickbite.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.quickbite.orderservice.dto.NotificationRequest;

@FeignClient(name = "notification-service")
public interface NotificationClient {

	@PostMapping("/api/notifications")
	void createNotification(@RequestBody NotificationRequest request);
}
