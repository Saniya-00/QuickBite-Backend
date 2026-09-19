package com.quickbite.paymentservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.paymentservice.dto.PaymentRequest;
import com.quickbite.paymentservice.dto.PaymentResponse;
import com.quickbite.paymentservice.entity.Payment;
import com.quickbite.paymentservice.repository.PaymentRepository;

@Service
public class PaymentService {

	private static final String PAYMENT_STATUS_SUCCESS = "SUCCESS";

	private final PaymentRepository paymentRepository;

	public PaymentService(PaymentRepository paymentRepository) {
		this.paymentRepository = paymentRepository;
	}

	@Transactional
	public PaymentResponse processPayment(PaymentRequest request) {
		Payment payment = new Payment(
				request.getOrderId(),
				request.getAmount(),
				PAYMENT_STATUS_SUCCESS);
		return toPaymentResponse(paymentRepository.save(payment));
	}

	private PaymentResponse toPaymentResponse(Payment payment) {
		return new PaymentResponse(
				payment.getPaymentId(),
				payment.getOrderId(),
				payment.getAmount(),
				payment.getPaymentStatus());
	}
}