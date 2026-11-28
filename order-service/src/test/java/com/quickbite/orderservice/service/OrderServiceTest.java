package com.quickbite.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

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
import com.quickbite.orderservice.dto.OrderStatusUpdateRequest;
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

	@Test
	void freeRiderCanApproveOrderAndProgressThroughLiveDelivery() {
		OrderService orderService = new OrderService(orderRepository, paymentClient, notificationClient, false);
		Order order = new Order(10L, 2L, new BigDecimal("420.00"), "ACCEPTED");
		order.setOrderId(505L);
		order.setDeliveryAddress("88 100ft Rd, Indiranagar, Bengaluru");
		order.setCustomerName("Aarav");

		when(orderRepository.findById(505L)).thenReturn(Optional.of(order));
		when(orderRepository.findByDeliveryPartnerIdAndStatusIn(eq(5L), any())).thenReturn(List.of());
		when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));

		OrderResponse assigned = orderService.assignDeliveryPartner(505L, 5L);
		assertEquals(5L, assigned.getDeliveryPartnerId());
		assertNotNull(assigned.getAssignedAt());
		assertEquals("88 100ft Rd, Indiranagar, Bengaluru", assigned.getDeliveryAddress());

		OrderStatusUpdateRequest pickupReq = new OrderStatusUpdateRequest();
		pickupReq.setStatus("OUT_FOR_DELIVERY");
		OrderResponse outForDelivery = orderService.updateOrderStatusForCaller(
				505L, pickupReq, "DELIVERY_PARTNER", 5L, null, false);
		assertEquals("OUT_FOR_DELIVERY", outForDelivery.getStatus());
		assertNotNull(outForDelivery.getPickedUpAt());

		OrderStatusUpdateRequest deliveredReq = new OrderStatusUpdateRequest();
		deliveredReq.setStatus("DELIVERED");
		OrderResponse delivered = orderService.updateOrderStatusForCaller(
				505L, deliveredReq, "DELIVERY_PARTNER", 5L, null, false);
		assertEquals("DELIVERED", delivered.getStatus());
		assertNotNull(delivered.getDeliveredAt());
	}

	@Test
	void busyRiderWithActiveOrderCannotApproveSecondOrder() {
		OrderService orderService = new OrderService(orderRepository, paymentClient, notificationClient, false);
		Order openOrder = new Order(11L, 2L, new BigDecimal("300.00"), "ACCEPTED");
		openOrder.setOrderId(601L);

		Order activeOrder = new Order(10L, 2L, new BigDecimal("200.00"), "OUT_FOR_DELIVERY");
		activeOrder.setOrderId(600L);
		activeOrder.setDeliveryPartnerId(5L);

		when(orderRepository.findById(601L)).thenReturn(Optional.of(openOrder));
		when(orderRepository.findByDeliveryPartnerIdAndStatusIn(eq(5L), any())).thenReturn(List.of(activeOrder));

		assertThrows(IllegalStateException.class, () -> orderService.assignDeliveryPartner(601L, 5L));
	}
}
