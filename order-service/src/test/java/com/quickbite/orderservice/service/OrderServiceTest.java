package com.quickbite.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.quickbite.orderservice.client.PaymentClient;
import com.quickbite.orderservice.dto.NotificationRequest;
import com.quickbite.orderservice.dto.OrderRequest;
import com.quickbite.orderservice.dto.OrderResponse;
import com.quickbite.orderservice.dto.PaymentResponse;
import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.exception.PaymentDeclinedException;
import com.quickbite.orderservice.exception.PaymentPendingException;
import com.quickbite.orderservice.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private PaymentClient paymentClient;

	@Mock
	private OrderPaymentStateService orderPaymentStateService;

	@Mock
	private NotificationDispatchService notificationDispatchService;

	@Test
	void orderIsPlacedOnlyAfterPaymentSuccess() {
		OrderService orderService = createService();
		Order order = order(301L, "PLACED");
		when(paymentClient.processPayment(any())).thenReturn(payment("SUCCESS"));
		when(orderPaymentStateService.setPaymentStatus(301L, "PLACED")).thenReturn(order);

		TransactionSynchronizationManager.initSynchronization();
		try {
			OrderResponse response = orderService.placeOrder(request());

			assertEquals(301L, response.getOrderId());
			assertEquals("PLACED", response.getStatus());
			TransactionSynchronizationManager.getSynchronizations()
					.forEach(synchronization -> synchronization.afterCommit());
			verify(notificationDispatchService).dispatch(any(NotificationRequest.class), eq("ORDER_PLACED"), eq(301L));
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void paymentFailureDoesNotReturnAPlacedOrder() {
		OrderService orderService = createService();
		when(paymentClient.processPayment(any())).thenReturn(payment("FAILED"));

		assertThrows(PaymentDeclinedException.class, () -> orderService.placeOrder(request()));

		verify(orderPaymentStateService).setPaymentStatus(301L, "PAYMENT_FAILED");
		verifyNoInteractions(notificationDispatchService);
	}

	@Test
	void paymentFallbackLeavesOrderPendingAndReportsUnavailable() {
		OrderService orderService = createService();
		when(paymentClient.processPayment(any())).thenReturn(payment("PENDING"));

		assertThrows(PaymentPendingException.class, () -> orderService.placeOrder(request()));

		verify(orderPaymentStateService).setPaymentStatus(301L, "PAYMENT_PENDING");
		verifyNoInteractions(notificationDispatchService);
	}

	private OrderService createService() {
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
			Order order = invocation.getArgument(0);
			order.setOrderId(301L);
			return order;
		});
		return new OrderService(
				orderRepository,
				paymentClient,
				orderPaymentStateService,
				notificationDispatchService,
				true);
	}

	private OrderRequest request() {
		OrderRequest request = new OrderRequest();
		request.setUserId(42L);
		request.setRestaurantId(9L);
		request.setTotalAmount(new BigDecimal("25.00"));
		return request;
	}

	private PaymentResponse payment(String status) {
		return new PaymentResponse(7L, 301L, new BigDecimal("25.00"), status);
	}

	private Order order(Long id, String status) {
		Order order = new Order(42L, 9L, new BigDecimal("25.00"), status);
		order.setOrderId(id);
		return order;
	}
}
