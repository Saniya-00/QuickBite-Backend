package com.quickbite.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.quickbite.orderservice.dto.PaymentRequest;

@FeignClient(name = "payment-service")
public interface PaymentClient {

	@PostMapping("/api/payments")
	void processPayment(@RequestBody PaymentRequest request);
}