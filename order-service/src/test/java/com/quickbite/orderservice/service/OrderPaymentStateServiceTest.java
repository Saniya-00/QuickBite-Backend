package com.quickbite.orderservice.service;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderPaymentStateServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderPaymentStateService orderPaymentStateService;

	@Test
	void paymentEventPlacesOnlyPendingOrders() {
		Order pendingOrder = order("PAYMENT_PENDING");
		when(orderRepository.findById(301L)).thenReturn(Optional.of(pendingOrder));

		orderPaymentStateService.confirmPaymentFromEvent(301L);

		verify(orderRepository).save(pendingOrder);
		org.junit.jupiter.api.Assertions.assertEquals("PLACED", pendingOrder.getStatus());
	}

	@Test
	void paymentEventDoesNotOverwriteLaterOrderStatus() {
		Order acceptedOrder = order("ACCEPTED");
		when(orderRepository.findById(301L)).thenReturn(Optional.of(acceptedOrder));

		orderPaymentStateService.confirmPaymentFromEvent(301L);

		verify(orderRepository, never()).save(acceptedOrder);
	}

	private Order order(String status) {
		Order order = new Order(42L, 9L, new BigDecimal("25.00"), status);
		order.setOrderId(301L);
		return order;
	}
}
