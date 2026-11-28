package com.quickbite.orderservice.service;

import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.quickbite.orderservice.client.PaymentClient;
import com.quickbite.orderservice.dto.NotificationRequest;
import com.quickbite.orderservice.dto.OrderRequest;
import com.quickbite.orderservice.dto.OrderResponse;
import com.quickbite.orderservice.dto.OrderStatusUpdateRequest;
import com.quickbite.orderservice.dto.PaymentRequest;
import com.quickbite.orderservice.dto.PaymentResponse;
import com.quickbite.orderservice.entity.Order;
import com.quickbite.orderservice.exception.PaymentDeclinedException;
import com.quickbite.orderservice.exception.PaymentPendingException;
import com.quickbite.orderservice.exception.ResourceNotFoundException;
import com.quickbite.orderservice.repository.OrderRepository;

@Service
public class OrderService {

	private static final String STATUS_PLACED = "PLACED";
	private final OrderRepository orderRepository;
	private final PaymentClient paymentClient;
	private final OrderPaymentStateService orderPaymentStateService;
	private final NotificationDispatchService notificationDispatchService;
	private final boolean notificationEnabled;

	@Autowired
	public OrderService(
			OrderRepository orderRepository,
			PaymentClient paymentClient,
			OrderPaymentStateService orderPaymentStateService,
			NotificationDispatchService notificationDispatchService,
			@Value("${notification.enabled:true}") boolean notificationEnabled) {
		this.orderRepository = orderRepository;
		this.paymentClient = paymentClient;
		this.orderPaymentStateService = orderPaymentStateService;
		this.notificationDispatchService = notificationDispatchService;
		this.notificationEnabled = notificationEnabled;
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

	public OrderResponse placeOrder(OrderRequest request) {
		Order order = new Order(
				request.getUserId(),
				request.getRestaurantId(),
				request.getTotalAmount(),
				"PAYMENT_PENDING");

		Order savedOrder = orderRepository.save(order);

		PaymentResponse paymentResponse = paymentClient.processPayment(new PaymentRequest(
				savedOrder.getOrderId(),
				savedOrder.getTotalAmount(),
				savedOrder.getUserId(),
				savedOrder.getRestaurantId()));

		if (paymentResponse != null && "SUCCESS".equalsIgnoreCase(paymentResponse.getPaymentStatus())) {
			Order confirmedOrder = orderPaymentStateService.setPaymentStatus(savedOrder.getOrderId(), STATUS_PLACED);
			scheduleNotification(confirmedOrder, "ORDER_PLACED", "Order placed",
				"Your order " + savedOrder.getOrderId() + " has been placed.");
			return toOrderResponse(confirmedOrder);
		}

		if (paymentResponse != null && "FAILED".equalsIgnoreCase(paymentResponse.getPaymentStatus())) {
			orderPaymentStateService.setPaymentStatus(savedOrder.getOrderId(), "PAYMENT_FAILED");
			throw new PaymentDeclinedException("Payment failed for order " + savedOrder.getOrderId());
		}

		orderPaymentStateService.setPaymentStatus(savedOrder.getOrderId(), "PAYMENT_PENDING");
		throw new PaymentPendingException("Payment status is pending for order " + savedOrder.getOrderId());
	}

	@Transactional
	public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
		Order order = findOrder(orderId);
		order.setStatus(request.getStatus().trim());
		Order savedOrder = orderRepository.save(order);
		scheduleStatusNotification(savedOrder);
		return toOrderResponse(savedOrder);
	}

	private void scheduleStatusNotification(Order order) {
		String status = order.getStatus().toUpperCase(Locale.ROOT);
		switch (status) {
			case "ACCEPTED" -> scheduleNotification(order, "ORDER_ACCEPTED", "Order accepted",
					"Restaurant accepted your order " + order.getOrderId() + ".");
			case "REJECTED" -> scheduleNotification(order, "ORDER_REJECTED", "Order rejected",
					"Restaurant rejected your order " + order.getOrderId() + ".");
			case "OUT_FOR_DELIVERY" -> scheduleNotification(order, "OUT_FOR_DELIVERY", "Order out for delivery",
					"Your order " + order.getOrderId() + " is out for delivery.");
			case "DELIVERED" -> scheduleNotification(order, "DELIVERED", "Order delivered",
					"Your order " + order.getOrderId() + " has been delivered.");
			default -> {
			}
		}
	}

	private void scheduleNotification(Order order, String type, String title, String message) {
		if (!notificationEnabled) {
			return;
		}

		NotificationRequest request = new NotificationRequest(
				order.getUserId(),
				order.getOrderId(),
				order.getRestaurantId(),
				type,
				title,
				message);
		Runnable sendNotification = () -> {
			notificationDispatchService.dispatch(request, type, order.getOrderId());
		};

		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					sendNotification.run();
				}
			});
		} else {
			sendNotification.run();
		}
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