package com.quickbite.orderservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.exception.ResourceNotFoundException;
import com.quickbite.orderservice.repository.OrderRepository;

@Service
public class OrderPaymentStateService {

	private static final String STATUS_PAYMENT_PENDING = "PAYMENT_PENDING";
	private static final String STATUS_PLACED = "PLACED";

	private final OrderRepository orderRepository;

	public OrderPaymentStateService(OrderRepository orderRepository) {
		this.orderRepository = orderRepository;
	}

	@Transactional
	public Order setPaymentStatus(Long orderId, String status) {
		Order order = orderRepository.findById(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));
		order.setStatus(status);
		return orderRepository.save(order);
	}

	@Transactional
	public void confirmPaymentFromEvent(Long orderId) {
		Order order = orderRepository.findById(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));
		if (STATUS_PAYMENT_PENDING.equals(order.getStatus())) {
			order.setStatus(STATUS_PLACED);
			orderRepository.save(order);
		}
	}
}
