package com.quickbite.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.quickbite.orderservice.dto.PaymentRequest;
import com.quickbite.orderservice.dto.PaymentResponse;

@FeignClient(name = "payment-service", fallbackFactory = PaymentClientFallbackFactory.class)
public interface PaymentClient {

	@PostMapping("/api/payments")
	PaymentResponse processPayment(@RequestBody PaymentRequest request);
}