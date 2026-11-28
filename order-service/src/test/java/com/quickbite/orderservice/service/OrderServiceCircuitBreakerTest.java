package com.quickbite.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.quickbite.orderservice.client.PaymentClient;
import com.quickbite.orderservice.dto.PaymentResponse;
import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.exception.PaymentDeclinedException;
import com.quickbite.orderservice.exception.PaymentPendingException;
import com.quickbite.orderservice.repository.OrderRepository;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

class OrderServiceCircuitBreakerTest {

	private CircuitBreaker createPaymentCircuitBreaker(Duration waitInOpen) {
		CircuitBreakerConfig config = CircuitBreakerConfig.custom()
				.slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
				.slidingWindowSize(10)
				.minimumNumberOfCalls(5)
				.failureRateThreshold(50f)
				.waitDurationInOpenState(waitInOpen)
				.permittedNumberOfCallsInHalfOpenState(3)
				.automaticTransitionFromOpenToHalfOpenEnabled(true)
				.ignoreExceptions(
						PaymentDeclinedException.class,
						FeignException.BadRequest.class,
						FeignException.Conflict.class)
				.build();
		return CircuitBreakerRegistry.of(config).circuitBreaker("paymentService");
	}

	@Test
	void circuitStaysClosedOpensOnThresholdFailsFastAndRecovers() throws InterruptedException {
		CircuitBreaker cb = createPaymentCircuitBreaker(Duration.ofMillis(120));
		assertEquals(CircuitBreaker.State.CLOSED, cb.getState());

		// Test 1: Normal operation stays CLOSED
		Supplier<String> okCall = CircuitBreaker.decorateSupplier(cb, () -> "SUCCESS");
		assertEquals("SUCCESS", okCall.get());
		assertEquals(CircuitBreaker.State.CLOSED, cb.getState());

		// Test 2: Repeated outages & timeouts reach threshold (5 calls, >=50% failure) -> OPEN
		AtomicInteger downstreamInvocations = new AtomicInteger();
		Supplier<String> failingCall = CircuitBreaker.decorateSupplier(cb, () -> {
			downstreamInvocations.incrementAndGet();
			throw new RuntimeException(new TimeoutException("Payment service timed out"));
		});

		for (int i = 0; i < 5; i++) {
			assertThrows(RuntimeException.class, failingCall::get);
		}
		assertEquals(CircuitBreaker.State.OPEN, cb.getState());

		// Fail fast while OPEN without invoking downstream supplier
		int beforeOpenCalls = downstreamInvocations.get();
		assertThrows(CallNotPermittedException.class, failingCall::get);
		assertEquals(beforeOpenCalls, downstreamInvocations.get());

		// Test 3: Wait OPEN duration -> HALF_OPEN -> 3 successes -> CLOSED
		Thread.sleep(160);
		assertEquals(CircuitBreaker.State.HALF_OPEN, cb.getState());
		for (int i = 0; i < 3; i++) {
			assertEquals("SUCCESS", okCall.get());
		}
		assertEquals(CircuitBreaker.State.CLOSED, cb.getState());

		// Failure in HALF_OPEN reopens the circuit
		cb.transitionToOpenState();
		Thread.sleep(160);
		assertEquals(CircuitBreaker.State.HALF_OPEN, cb.getState());
		assertThrows(RuntimeException.class, failingCall::get);
		assertThrows(RuntimeException.class, failingCall::get);
		assertThrows(RuntimeException.class, failingCall::get);
		assertEquals(CircuitBreaker.State.OPEN, cb.getState());
	}

	@Test
	void validationAndBusinessErrorsAreIgnoredAndDoNotTripCircuit() {
		CircuitBreaker cb = createPaymentCircuitBreaker(Duration.ofSeconds(30));
		Request req = Request.create(
				Request.HttpMethod.POST,
				"/api/payments",
				Map.of(),
				new byte[0],
				StandardCharsets.UTF_8,
				new RequestTemplate());

		Supplier<String> badRequestCall = CircuitBreaker.decorateSupplier(cb, () -> {
			throw new FeignException.BadRequest("Validation error", req, null, null);
		});
		Supplier<String> conflictCall = CircuitBreaker.decorateSupplier(cb, () -> {
			throw new FeignException.Conflict("Conflict", req, null, null);
		});

		for (int i = 0; i < 6; i++) {
			assertThrows(FeignException.BadRequest.class, badRequestCall::get);
			assertThrows(FeignException.Conflict.class, conflictCall::get);
		}

		assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
		assertEquals(0, cb.getMetrics().getNumberOfFailedCalls());
	}

	@Test
	void retryPaymentSucceedsIdempotentlyAndHandlesOutageGracefully() {
		OrderRepository orderRepository = mock(OrderRepository.class);
		PaymentClient paymentClient = mock(PaymentClient.class);
		OrderPaymentStateService stateService = mock(OrderPaymentStateService.class);
		NotificationDispatchService notificationDispatchService = mock(NotificationDispatchService.class);

		OrderService orderService = new OrderService(
				orderRepository, paymentClient, stateService, notificationDispatchService, true);

		// Already placed order returns immediately without charging again
		Order alreadyPlaced = new Order(10L, 1L, new BigDecimal("250.00"), "PLACED");
		alreadyPlaced.setOrderId(77L);
		when(orderRepository.findById(77L)).thenReturn(Optional.of(alreadyPlaced));

		var alreadyRes = orderService.retryPaymentForOrder(77L, "CUSTOMER", 10L);
		assertEquals("PLACED", alreadyRes.getStatus());
		verify(paymentClient, never()).processPayment(any());

		// Pending order stays PAYMENT_PENDING with friendly 30s message on outage
		Order pendingOrder = new Order(10L, 1L, new BigDecimal("250.00"), "PAYMENT_PENDING");
		pendingOrder.setOrderId(78L);
		when(orderRepository.findById(78L)).thenReturn(Optional.of(pendingOrder));
		when(paymentClient.processPayment(any())).thenReturn(new PaymentResponse(null, 78L, new BigDecimal("250.00"), "PENDING"));

		PaymentPendingException pendingEx = assertThrows(
				PaymentPendingException.class,
				() -> orderService.retryPaymentForOrder(78L, "CUSTOMER", 10L));
		assertEquals("Payment service is temporarily unavailable. Please try again in 30 seconds.", pendingEx.getMessage());
		assertEquals(78L, pendingEx.getOrderId());
		assertEquals(30, pendingEx.getRetryAfterSeconds());

		// When payment-service recovers, retry transitions order to PLACED
		when(paymentClient.processPayment(any())).thenReturn(new PaymentResponse(9L, 78L, new BigDecimal("250.00"), "SUCCESS"));
		Order confirmed = new Order(10L, 1L, new BigDecimal("250.00"), "PLACED");
		confirmed.setOrderId(78L);
		when(stateService.setPaymentStatus(78L, "PLACED")).thenReturn(confirmed);

		TransactionSynchronizationManager.initSynchronization();
		try {
			var recoveredRes = orderService.retryPaymentForOrder(78L, "CUSTOMER", 10L);
			assertEquals("PLACED", recoveredRes.getStatus());
			TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
			verify(notificationDispatchService).dispatch(any(), eq("ORDER_PLACED"), eq(78L));
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}
}
