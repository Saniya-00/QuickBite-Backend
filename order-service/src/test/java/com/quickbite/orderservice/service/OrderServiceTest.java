package com.quickbite.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.quickbite.orderservice.client.NotificationClient;
import com.quickbite.orderservice.client.PaymentClient;
import com.quickbite.orderservice.dto.NotificationRequest;
import com.quickbite.orderservice.dto.OrderRequest;
import com.quickbite.orderservice.dto.OrderResponse;
import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private PaymentClient paymentClient;

	@Mock
	private NotificationClient notificationClient;

	@Test
	void orderPlacementSucceedsWhenNotificationServiceIsUnavailable() {
		OrderService orderService = new OrderService(orderRepository, paymentClient, notificationClient, true);
		OrderRequest request = new OrderRequest();
		request.setUserId(42L);
		request.setRestaurantId(9L);
		request.setTotalAmount(new BigDecimal("25.00"));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
			Order order = invocation.getArgument(0);
			order.setOrderId(301L);
			return order;
		});
		doThrow(new RuntimeException("Notification service unavailable"))
				.when(notificationClient).createNotification(any(NotificationRequest.class));

		TransactionSynchronizationManager.initSynchronization();
		try {
			OrderResponse response = orderService.placeOrder(request);

			assertEquals(301L, response.getOrderId());
			assertEquals("PLACED", response.getStatus());
			TransactionSynchronizationManager.getSynchronizations()
					.forEach(synchronization -> synchronization.afterCommit());
			verify(notificationClient).createNotification(any(NotificationRequest.class));
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}
}
