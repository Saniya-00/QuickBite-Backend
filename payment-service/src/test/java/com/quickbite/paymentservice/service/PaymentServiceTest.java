package com.quickbite.paymentservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.quickbite.paymentservice.dto.PaymentRequest;
import com.quickbite.paymentservice.entity.Payment;
import com.quickbite.paymentservice.exception.PaymentConflictException;
import com.quickbite.paymentservice.repository.PaymentOutboxRepository;
import com.quickbite.paymentservice.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private PaymentOutboxRepository paymentOutboxRepository;

	@InjectMocks
	private PaymentService paymentService;

	@Test
	void sameOrderAndAmountReturnsExistingPaymentAndKeepsOneOutboxEvent() {
		PaymentRequest request = request("25.00");
		Payment payment = new Payment(301L, new BigDecimal("25.00"), "SUCCESS");
		payment.setPaymentId(7L);
		when(paymentRepository.findByOrderId(301L)).thenReturn(Optional.of(payment));

		var response = paymentService.processPayment(request);
		var duplicateResponse = paymentService.processPayment(request);

		assertEquals(7L, response.getPaymentId());
		assertEquals(7L, duplicateResponse.getPaymentId());
		assertEquals("SUCCESS", response.getPaymentStatus());
		verify(paymentRepository, times(2)).insertIfAbsent(301L, new BigDecimal("25.00"));
		verify(paymentOutboxRepository, times(2))
				.insertIfAbsent(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(7L),
						org.mockito.ArgumentMatchers.eq(301L), org.mockito.ArgumentMatchers.eq(42L),
						org.mockito.ArgumentMatchers.eq(9L), org.mockito.ArgumentMatchers.eq(new BigDecimal("25.00")),
						org.mockito.ArgumentMatchers.any());
	}

	@Test
	void successfulPaymentCreatesOutboxEventForOrderOwner() {
		PaymentRequest request = request("25.00");
		Payment payment = new Payment(301L, new BigDecimal("25.00"), "SUCCESS");
		payment.setPaymentId(7L);
		when(paymentRepository.insertIfAbsent(301L, new BigDecimal("25.00"))).thenReturn(1);
		when(paymentRepository.findByOrderId(301L)).thenReturn(Optional.of(payment));
		when(paymentOutboxRepository.insertIfAbsent(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.eq(7L),
				org.mockito.ArgumentMatchers.eq(301L),
				org.mockito.ArgumentMatchers.eq(42L),
				org.mockito.ArgumentMatchers.eq(9L),
				org.mockito.ArgumentMatchers.eq(new BigDecimal("25.00")),
				org.mockito.ArgumentMatchers.any())).thenReturn(1);

		var response = paymentService.processPayment(request);

		assertEquals("SUCCESS", response.getPaymentStatus());
		verify(paymentOutboxRepository).insertIfAbsent(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.eq(7L),
				org.mockito.ArgumentMatchers.eq(301L),
				org.mockito.ArgumentMatchers.eq(42L),
				org.mockito.ArgumentMatchers.eq(9L),
				org.mockito.ArgumentMatchers.eq(new BigDecimal("25.00")),
				org.mockito.ArgumentMatchers.any());
	}

	@Test
	void differentAmountForAnAlreadyPaidOrderIsRejected() {
		PaymentRequest request = request("30.00");
		when(paymentRepository.findByOrderId(301L))
				.thenReturn(Optional.of(new Payment(301L, new BigDecimal("25.00"), "SUCCESS")));

		assertThrows(PaymentConflictException.class, () -> paymentService.processPayment(request));

		verify(paymentOutboxRepository, never()).insertIfAbsent(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any());
	}

	private PaymentRequest request(String amount) {
		PaymentRequest request = new PaymentRequest();
		request.setOrderId(301L);
		request.setAmount(new BigDecimal(amount));
		request.setUserId(42L);
		request.setRestaurantId(9L);
		return request;
	}
}
