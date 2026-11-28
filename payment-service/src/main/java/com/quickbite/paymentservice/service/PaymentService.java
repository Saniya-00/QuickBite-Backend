package com.quickbite.paymentservice.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.paymentservice.dto.PaymentRequest;
import com.quickbite.paymentservice.dto.PaymentResponse;
import com.quickbite.paymentservice.entity.Payment;
import com.quickbite.paymentservice.exception.PaymentConflictException;
import com.quickbite.paymentservice.repository.PaymentRepository;
import com.quickbite.paymentservice.repository.PaymentOutboxRepository;

@Service
public class PaymentService {

	private static final String PAYMENT_STATUS_SUCCESS = "SUCCESS";

	private final PaymentRepository paymentRepository;
	private final PaymentOutboxRepository paymentOutboxRepository;

	public PaymentService(PaymentRepository paymentRepository, PaymentOutboxRepository paymentOutboxRepository) {
		this.paymentRepository = paymentRepository;
		this.paymentOutboxRepository = paymentOutboxRepository;
	}

	@Transactional
	public PaymentResponse processPayment(PaymentRequest request) {
		paymentRepository.insertIfAbsent(request.getOrderId(), request.getAmount());
		Payment payment = paymentRepository.findByOrderId(request.getOrderId())
				.orElseThrow(() -> new IllegalStateException("Payment insert did not produce a payment record"));

		if (payment.getAmount().compareTo(request.getAmount()) != 0) {
			throw new PaymentConflictException("Order already has a payment with a different amount");
		}

		if (request.getUserId() != null) {
			paymentOutboxRepository.insertIfAbsent(
					UUID.randomUUID().toString(),
					payment.getPaymentId(),
					payment.getOrderId(),
					request.getUserId(),
					request.getRestaurantId(),
					payment.getAmount(),
					Instant.now());
		}

		return toPaymentResponse(payment);
	}

	private PaymentResponse toPaymentResponse(Payment payment) {
		return new PaymentResponse(
				payment.getPaymentId(),
				payment.getOrderId(),
				payment.getAmount(),
				payment.getPaymentStatus());
	}
}