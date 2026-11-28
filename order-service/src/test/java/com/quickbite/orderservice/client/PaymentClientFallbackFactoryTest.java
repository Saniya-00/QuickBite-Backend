package com.quickbite.orderservice.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.quickbite.orderservice.dto.PaymentRequest;
import com.quickbite.orderservice.exception.PaymentDeclinedException;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;

class PaymentClientFallbackFactoryTest {

	@Test
	void fallbackNeverReportsPaymentSuccessOnOutage() {
		PaymentClient client = new PaymentClientFallbackFactory()
				.create(new IllegalStateException("Payment service unavailable"));

		var response = client.processPayment(new PaymentRequest(301L, new BigDecimal("25.00")));

		assertEquals("PENDING", response.getPaymentStatus());
		assertEquals(301L, response.getOrderId());
	}

	@Test
	void fallbackPropagatesValidationRejectionWithoutReportingOutage() {
		Request req = Request.create(
				Request.HttpMethod.POST,
				"/api/payments",
				Map.of(),
				new byte[0],
				StandardCharsets.UTF_8,
				new RequestTemplate());
		FeignException badRequest = new FeignException.BadRequest("Invalid payment", req, null, null);

		PaymentClient client = new PaymentClientFallbackFactory().create(badRequest);

		assertThrows(PaymentDeclinedException.class,
				() -> client.processPayment(new PaymentRequest(301L, new BigDecimal("25.00"))));
	}
}
