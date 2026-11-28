package com.quickbite.notificationservice.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.notificationservice.dto.NotificationRequest;
import com.quickbite.notificationservice.dto.NotificationResponse;
import com.quickbite.notificationservice.service.NotificationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@PostMapping
	public ResponseEntity<NotificationResponse> create(@Valid @RequestBody NotificationRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.create(request));
	}

	@GetMapping("/user/{userId}")
	public ResponseEntity<List<NotificationResponse>> getByUser(@PathVariable Long userId) {
		return ResponseEntity.ok(notificationService.getByUser(userId));
	}

	@GetMapping("/restaurant/{restaurantId}")
	public ResponseEntity<List<NotificationResponse>> getByRestaurant(@PathVariable Long restaurantId) {
		return ResponseEntity.ok(notificationService.getByRestaurant(restaurantId));
	}

	@GetMapping("/user/{userId}/unread-count")
	public ResponseEntity<Long> getUnreadCount(@PathVariable Long userId) {
		return ResponseEntity.ok(notificationService.getUnreadCount(userId));
	}

	@PutMapping("/{id}/read")
	public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
		return ResponseEntity.ok(notificationService.markAsRead(id));
	}

	@PutMapping("/user/{userId}/read-all")
	public ResponseEntity<Void> markAllAsRead(@PathVariable Long userId) {
		notificationService.markAllAsRead(userId);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		notificationService.delete(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/health")
	public ResponseEntity<String> health() {
		return ResponseEntity.ok("UP");
	}
}
