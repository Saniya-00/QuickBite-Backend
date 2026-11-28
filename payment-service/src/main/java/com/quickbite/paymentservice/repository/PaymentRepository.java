package com.quickbite.paymentservice.repository;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quickbite.paymentservice.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByOrderId(Long orderId);

	@Modifying
	@Query(value = """
			INSERT INTO payment (order_id, amount, payment_status)
			VALUES (:orderId, :amount, 'SUCCESS')
			ON CONFLICT (order_id) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(@Param("orderId") Long orderId, @Param("amount") BigDecimal amount);
}
