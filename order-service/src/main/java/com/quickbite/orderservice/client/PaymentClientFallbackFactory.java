package com.quickbite.orderservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import com.quickbite.orderservice.dto.PaymentResponse;
import com.quickbite.orderservice.exception.PaymentDeclinedException;

import feign.FeignException;

@Component
public class PaymentClientFallbackFactory implements FallbackFactory<PaymentClient> {

	private static final Logger LOGGER = LoggerFactory.getLogger(PaymentClientFallbackFactory.class);

	@Override
	public PaymentClient create(Throwable cause) {
		return request -> {
			Long orderId = request != null ? request.getOrderId() : null;
			if (cause instanceof FeignException.FeignClientException clientEx) {
				LOGGER.warn("Payment rejected by business validation for orderId={} status={}",
						orderId, clientEx.status(), cause);
				throw new PaymentDeclinedException(
						"Payment could not be completed for order " + orderId + ". Please verify payment details.");
			}
			LOGGER.warn("Payment Service fallback triggered for orderId={} cause={}",
					orderId,
					cause != null ? cause.getClass().getSimpleName() + ": " + cause.getMessage() : "unknown",
					cause);
			return new PaymentResponse(
					null,
					orderId,
					request != null ? request.getAmount() : null,
					"PENDING");
		};
	}
}
