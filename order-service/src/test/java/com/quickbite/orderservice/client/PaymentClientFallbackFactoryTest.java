package com.quickbite.orderservice.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.quickbite.orderservice.dto.PaymentRequest;

class PaymentClientFallbackFactoryTest {

	@Test
	void fallbackNeverReportsPaymentSuccess() {
		PaymentClient client = new PaymentClientFallbackFactory()
				.create(new IllegalStateException("Payment service unavailable"));

		var response = client.processPayment(new PaymentRequest(301L, new BigDecimal("25.00")));

		assertEquals("PENDING", response.getPaymentStatus());
		assertEquals(301L, response.getOrderId());
	}
}
