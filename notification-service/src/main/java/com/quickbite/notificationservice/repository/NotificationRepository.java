package com.quickbite.notificationservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.notificationservice.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

	List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

	List<Notification> findByRestaurantIdOrderByCreatedAtDesc(Long restaurantId);

	long countByUserIdAndIsReadFalse(Long userId);

	List<Notification> findByUserIdAndIsReadFalse(Long userId);

	Optional<Notification> findByEventId(String eventId);
}
