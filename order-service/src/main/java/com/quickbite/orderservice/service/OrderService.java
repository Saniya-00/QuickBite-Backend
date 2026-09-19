package com.quickbite.orderservice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.orderservice.client.PaymentClient;
import com.quickbite.orderservice.dto.OrderRequest;
import com.quickbite.orderservice.dto.OrderResponse;
import com.quickbite.orderservice.dto.OrderStatusUpdateRequest;
import com.quickbite.orderservice.dto.PaymentRequest;
import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.exception.ResourceNotFoundException;
import com.quickbite.orderservice.repository.OrderRepository;

@Service
public class OrderService {

	private static final String STATUS_PLACED = "PLACED";

	private final OrderRepository orderRepository;
	private final PaymentClient paymentClient;

	public OrderService(OrderRepository orderRepository, PaymentClient paymentClient) {
		this.orderRepository = orderRepository;
		this.paymentClient = paymentClient;
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listOrders() {
		return orderRepository.findAll().stream().map(this::toOrderResponse).toList();
	}

	@Transactional(readOnly = true)
	public OrderResponse getOrder(Long orderId) {
		return toOrderResponse(findOrder(orderId));
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listOrdersByUser(Long userId) {
		return orderRepository.findByUserId(userId).stream().map(this::toOrderResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listOrdersByRestaurant(Long restaurantId) {
		return orderRepository.findByRestaurantId(restaurantId).stream().map(this::toOrderResponse).toList();
	}

	@Transactional
	public OrderResponse placeOrder(OrderRequest request) {
		Order order = new Order(
				request.getUserId(),
				request.getRestaurantId(),
				request.getTotalAmount(),
				STATUS_PLACED);

		Order savedOrder = orderRepository.save(order);

		paymentClient.processPayment(new PaymentRequest(
				savedOrder.getOrderId(),
				savedOrder.getTotalAmount()));

		return toOrderResponse(savedOrder);
	}

	@Transactional
	public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
		Order order = findOrder(orderId);
		order.setStatus(request.getStatus().trim());
		return toOrderResponse(orderRepository.save(order));
	}

	private Order findOrder(Long orderId) {
		return orderRepository.findById(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));
	}

	private OrderResponse toOrderResponse(Order order) {
		return new OrderResponse(
				order.getOrderId(),
				order.getUserId(),
				order.getRestaurantId(),
				order.getTotalAmount(),
				order.getStatus());
	}
}