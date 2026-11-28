package com.quickbite.paymentservice.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.paymentservice.entity.PaymentOutboxEvent;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutboxEvent, String> {

	List<PaymentOutboxEvent> findTop100ByPublishedAtIsNullOrderByOccurredAtAsc();

	@Modifying
	@Query(value = """
			INSERT INTO payment_outbox
				(event_id, payment_id, order_id, user_id, restaurant_id, amount, occurred_at)
			VALUES
				(:eventId, :paymentId, :orderId, :userId, :restaurantId, :amount, :occurredAt)
			ON CONFLICT (payment_id) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(
			@Param("eventId") String eventId,
			@Param("paymentId") Long paymentId,
			@Param("orderId") Long orderId,
			@Param("userId") Long userId,
			@Param("restaurantId") Long restaurantId,
			@Param("amount") BigDecimal amount,
			@Param("occurredAt") Instant occurredAt);
}
