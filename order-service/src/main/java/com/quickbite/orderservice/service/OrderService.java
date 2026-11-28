package com.quickbite.orderservice.service;

import java.time.Instant;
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
import com.quickbite.orderservice.exception.ForbiddenException;
import com.quickbite.orderservice.exception.PaymentDeclinedException;
import com.quickbite.orderservice.exception.PaymentPendingException;
import com.quickbite.orderservice.exception.ResourceNotFoundException;
import com.quickbite.orderservice.repository.OrderRepository;

@Service
public class OrderService {

	private static final String STATUS_PLACED = "PLACED";
	private static final List<String> ELIGIBLE_PICKUP_STATUSES = List.of("ACCEPTED", "PREPARING");
	private static final List<String> ACTIVE_RIDER_STATUSES = List.of("ACCEPTED", "PREPARING", "OUT_FOR_DELIVERY");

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
	public OrderResponse getOrderForCaller(Long orderId, String callerRole, Long callerUserId, Long callerRestaurantId) {
		Order order = findOrder(orderId);
		if ("ADMIN".equals(callerRole)) {
			return toOrderResponse(order);
		}
		if ("CUSTOMER".equals(callerRole) && callerUserId != null && order.getUserId().equals(callerUserId)) {
			return toOrderResponse(order);
		}
		if ("RESTAURANT".equals(callerRole) && callerRestaurantId != null
				&& order.getRestaurantId().equals(callerRestaurantId)) {
			return toOrderResponse(order);
		}
		if ("DELIVERY_PARTNER".equals(callerRole) && callerUserId != null
				&& (callerUserId.equals(order.getDeliveryPartnerId())
						|| (order.getDeliveryPartnerId() == null
								&& ELIGIBLE_PICKUP_STATUSES.contains(order.getStatus().toUpperCase(Locale.ROOT))))) {
			return toOrderResponse(order);
		}
		throw new ForbiddenException("You do not have access to this order");
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listOrdersByUser(Long userId) {
		return orderRepository.findByUserId(userId).stream().map(this::toOrderResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listOrdersByRestaurant(Long restaurantId) {
		return orderRepository.findByRestaurantId(restaurantId).stream().map(this::toOrderResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listAvailableForDelivery() {
		return orderRepository.findByDeliveryPartnerIdIsNullAndStatusIn(ELIGIBLE_PICKUP_STATUSES).stream()
				.map(this::toOrderResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<OrderResponse> listMyDeliveries(Long deliveryPartnerId) {
		return orderRepository.findByDeliveryPartnerId(deliveryPartnerId).stream()
				.map(this::toOrderResponse)
				.toList();
	}

	@Transactional
	public OrderResponse assignDeliveryPartner(Long orderId, Long deliveryPartnerId) {
		Order order = findOrder(orderId);
		String status = order.getStatus().toUpperCase(Locale.ROOT);
		if (!ELIGIBLE_PICKUP_STATUSES.contains(status)) {
			throw new ForbiddenException("Order is not ready for delivery assignment");
		}
		if (order.getDeliveryPartnerId() != null && !order.getDeliveryPartnerId().equals(deliveryPartnerId)) {
			throw new IllegalStateException("Order is already claimed by another delivery rider");
		}
		List<Order> activeForRider = orderRepository.findByDeliveryPartnerIdAndStatusIn(
				deliveryPartnerId, ACTIVE_RIDER_STATUSES);
		boolean busyWithAnotherOrder = activeForRider.stream()
				.anyMatch(o -> !o.getOrderId().equals(orderId));
		if (busyWithAnotherOrder) {
			throw new IllegalStateException("Finish or release your active delivery before accepting a new order");
		}
		order.setDeliveryPartnerId(deliveryPartnerId);
		if (order.getAssignedAt() == null) {
			order.setAssignedAt(Instant.now());
		}
		Order saved = orderRepository.save(order);
		scheduleNotification(saved, "RIDER_ASSIGNED", "Delivery rider assigned",
				"A QuickBite delivery partner accepted order " + saved.getOrderId() + " and is on the way to the kitchen.");
		return toOrderResponse(saved);
	}

	@Transactional
	public OrderResponse releaseDeliveryPartner(Long orderId, Long callerUserId, String callerRole) {
		Order order = findOrder(orderId);
		if (!"ADMIN".equals(callerRole)
				&& (order.getDeliveryPartnerId() == null || !order.getDeliveryPartnerId().equals(callerUserId))) {
			throw new ForbiddenException("You can only release your own delivery assignment");
		}
		if ("DELIVERED".equalsIgnoreCase(order.getStatus())) {
			throw new ForbiddenException("Delivered orders cannot be released");
		}
		order.setDeliveryPartnerId(null);
		order.setAssignedAt(null);
		return toOrderResponse(orderRepository.save(order));
	}

	public OrderResponse placeOrder(OrderRequest request) {
		Order order = new Order(
				request.getUserId(),
				request.getRestaurantId(),
				request.getTotalAmount(),
				"PAYMENT_PENDING");
		order.setDeliveryAddress(trimOrNull(request.getDeliveryAddress()));
		order.setCustomerName(trimOrNull(request.getCustomerName()));
		order.setCustomerPhone(trimOrNull(request.getCustomerPhone()));
		order.setDeliveryInstructions(trimOrNull(request.getDeliveryInstructions()));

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
		throw new PaymentPendingException(
				"Payment service is temporarily unavailable. Please try again in 30 seconds.",
				savedOrder.getOrderId(),
				30);
	}

	public OrderResponse retryPaymentForOrder(Long orderId, String callerRole, Long callerUserId) {
		Order order = findOrder(orderId);
		if (!"ADMIN".equals(callerRole)
				&& (!"CUSTOMER".equals(callerRole) || callerUserId == null || !order.getUserId().equals(callerUserId))) {
			throw new ForbiddenException("You can only retry payment for your own orders");
		}
		String currentStatus = order.getStatus().toUpperCase(Locale.ROOT);
		if (List.of("PLACED", "ACCEPTED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED").contains(currentStatus)) {
			return toOrderResponse(order);
		}

		PaymentResponse paymentResponse = paymentClient.processPayment(new PaymentRequest(
				order.getOrderId(),
				order.getTotalAmount(),
				order.getUserId(),
				order.getRestaurantId()));

		if (paymentResponse != null && "SUCCESS".equalsIgnoreCase(paymentResponse.getPaymentStatus())) {
			Order confirmedOrder = orderPaymentStateService.setPaymentStatus(order.getOrderId(), STATUS_PLACED);
			scheduleNotification(confirmedOrder, "ORDER_PLACED", "Order placed",
					"Your order " + order.getOrderId() + " has been placed.");
			return toOrderResponse(confirmedOrder);
		}

		if (paymentResponse != null && "FAILED".equalsIgnoreCase(paymentResponse.getPaymentStatus())) {
			orderPaymentStateService.setPaymentStatus(order.getOrderId(), "PAYMENT_FAILED");
			throw new PaymentDeclinedException("Payment failed for order " + order.getOrderId());
		}

		orderPaymentStateService.setPaymentStatus(order.getOrderId(), "PAYMENT_PENDING");
		throw new PaymentPendingException(
				"Payment service is temporarily unavailable. Please try again in 30 seconds.",
				order.getOrderId(),
				30);
	}

	@Transactional
	public OrderResponse updateOrderStatus(Long orderId, OrderStatusUpdateRequest request) {
		Order order = findOrder(orderId);
		order.setStatus(request.getStatus().trim().toUpperCase(Locale.ROOT));
		Order savedOrder = orderRepository.save(order);
		scheduleStatusNotification(savedOrder);
		return toOrderResponse(savedOrder);
	}

	@Transactional
	public OrderResponse updateOrderStatusForCaller(Long orderId, OrderStatusUpdateRequest request,
			String callerRole, Long callerUserId, Long callerRestaurantId, boolean isInternalService) {
		Order order = findOrder(orderId);
		String nextStatus = request.getStatus().trim().toUpperCase(Locale.ROOT);

		if (!isInternalService && !"ADMIN".equals(callerRole)) {
			if ("RESTAURANT".equals(callerRole)) {
				if (callerRestaurantId == null || !order.getRestaurantId().equals(callerRestaurantId)) {
					throw new ForbiddenException("You can only update orders for your own restaurant");
				}
				if (!List.of("ACCEPTED", "PREPARING", "REJECTED").contains(nextStatus)) {
					throw new ForbiddenException("Restaurant cannot transition order to " + nextStatus);
				}
			} else if ("DELIVERY_PARTNER".equals(callerRole)) {
				if (callerUserId == null || order.getDeliveryPartnerId() == null
						|| !order.getDeliveryPartnerId().equals(callerUserId)) {
					throw new ForbiddenException("You can only update your own assigned deliveries");
				}
				if (!List.of("OUT_FOR_DELIVERY", "DELIVERED").contains(nextStatus)) {
					throw new ForbiddenException("Delivery partner cannot transition order to " + nextStatus);
				}
			} else {
				throw new ForbiddenException("Forbidden: insufficient role permissions");
			}
		}

		order.setStatus(nextStatus);
		if ("OUT_FOR_DELIVERY".equals(nextStatus)) {
			order.setPickedUpAt(Instant.now());
		} else if ("DELIVERED".equals(nextStatus)) {
			order.setDeliveredAt(Instant.now());
		}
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
		OrderResponse response = new OrderResponse(
				order.getOrderId(),
				order.getUserId(),
				order.getRestaurantId(),
				order.getTotalAmount(),
				order.getStatus(),
				order.getDeliveryPartnerId());
		response.setDeliveryAddress(order.getDeliveryAddress());
		response.setCustomerName(order.getCustomerName());
		response.setCustomerPhone(order.getCustomerPhone());
		response.setDeliveryInstructions(order.getDeliveryInstructions());
		response.setAssignedAt(order.getAssignedAt());
		response.setPickedUpAt(order.getPickedUpAt());
		response.setDeliveredAt(order.getDeliveredAt());
		return response;
	}

	private static String trimOrNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
