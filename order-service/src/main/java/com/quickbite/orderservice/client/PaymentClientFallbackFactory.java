package com.quickbite.orderservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import com.quickbite.orderservice.dto.PaymentRequest;
import com.quickbite.orderservice.dto.PaymentResponse;

@Component
public class PaymentClientFallbackFactory implements FallbackFactory<PaymentClient> {

	private static final Logger LOGGER = LoggerFactory.getLogger(PaymentClientFallbackFactory.class);

	@Override
	public PaymentClient create(Throwable cause) {
		LOGGER.warn("Payment Service call failed; payment outcome is pending", cause);
		return request -> new PaymentResponse(
				null,
				request.getOrderId(),
				request.getAmount(),
				"PENDING");
	}
}
