package com.quickbite.paymentservice.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.quickbite.paymentservice.dto.PaymentRequest;
import com.quickbite.paymentservice.dto.PaymentResponse;
import com.quickbite.paymentservice.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@GetMapping
	public ResponseEntity<List<PaymentResponse>> listPayments(
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole) {
		if (!"ADMIN".equals(callerRole)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden: requires ADMIN role");
		}
		return ResponseEntity.ok(paymentService.listPayments());
	}

	@GetMapping("/order/{orderId}")
	public ResponseEntity<List<PaymentResponse>> listPaymentsByOrder(
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole) {
		if (callerRole == null || callerRole.isBlank()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
		}
		return ResponseEntity.ok(paymentService.listPaymentsByOrder(orderId));
	}

	@PostMapping
	public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.processPayment(request));
	}
}
