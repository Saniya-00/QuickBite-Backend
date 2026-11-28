package com.quickbite.orderservice.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.orderservice.dto.OrderRequest;
import com.quickbite.orderservice.dto.OrderResponse;
import com.quickbite.orderservice.dto.OrderStatusUpdateRequest;
import com.quickbite.orderservice.exception.ForbiddenException;
import com.quickbite.orderservice.exception.UnauthorizedException;
import com.quickbite.orderservice.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

	private final OrderService orderService;
	private final String internalSecret;

	public OrderController(OrderService orderService, @Value("${jwt.secret:}") String internalSecret) {
		this.orderService = orderService;
		this.internalSecret = internalSecret;
	}

	@GetMapping
	public ResponseEntity<List<OrderResponse>> listOrders(
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole) {
		requireRole(callerRole, "ADMIN");
		return ResponseEntity.ok(orderService.listOrders());
	}

	@GetMapping("/{orderId}")
	public ResponseEntity<OrderResponse> getOrder(
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireAuthenticated(callerRole);
		return ResponseEntity.ok(
				orderService.getOrderForCaller(orderId, callerRole, callerUserId, callerRestaurantId));
	}

	@GetMapping("/user/{userId}")
	public ResponseEntity<List<OrderResponse>> listOrdersByUser(
			@PathVariable Long userId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId) {
		requireRole(callerRole, "CUSTOMER", "ADMIN");
		if ("CUSTOMER".equals(callerRole) && (callerUserId == null || !callerUserId.equals(userId))) {
			throw new ForbiddenException("You can only view your own orders");
		}
		return ResponseEntity.ok(orderService.listOrdersByUser(userId));
	}

	@GetMapping("/restaurant/{restaurantId}")
	public ResponseEntity<List<OrderResponse>> listOrdersByRestaurant(
			@PathVariable Long restaurantId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRole(callerRole, "RESTAURANT", "ADMIN");
		if ("RESTAURANT".equals(callerRole)
				&& (callerRestaurantId == null || !callerRestaurantId.equals(restaurantId))) {
			throw new ForbiddenException("You can only view orders for your own restaurant");
		}
		return ResponseEntity.ok(orderService.listOrdersByRestaurant(restaurantId));
	}

	@GetMapping("/delivery/available")
	public ResponseEntity<List<OrderResponse>> listAvailableForDelivery(
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole) {
		requireRole(callerRole, "DELIVERY_PARTNER", "ADMIN");
		return ResponseEntity.ok(orderService.listAvailableForDelivery());
	}

	@GetMapping("/delivery/my")
	public ResponseEntity<List<OrderResponse>> listMyDeliveries(
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId) {
		requireRole(callerRole, "DELIVERY_PARTNER", "ADMIN");
		if (callerUserId == null) {
			throw new UnauthorizedException("Missing user identity");
		}
		return ResponseEntity.ok(orderService.listMyDeliveries(callerUserId));
	}

	@PostMapping("/{orderId}/assign")
	public ResponseEntity<OrderResponse> assignDeliveryPartner(
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId) {
		requireRole(callerRole, "DELIVERY_PARTNER", "ADMIN");
		if (callerUserId == null) {
			throw new UnauthorizedException("Missing user identity");
		}
		return ResponseEntity.ok(orderService.assignDeliveryPartner(orderId, callerUserId));
	}

	@PostMapping("/{orderId}/release")
	public ResponseEntity<OrderResponse> releaseDeliveryPartner(
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId) {
		requireRole(callerRole, "DELIVERY_PARTNER", "ADMIN");
		return ResponseEntity.ok(orderService.releaseDeliveryPartner(orderId, callerUserId, callerRole));
	}

	@PostMapping
	public ResponseEntity<OrderResponse> placeOrder(
			@Valid @RequestBody OrderRequest request,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId) {
		requireRole(callerRole, "CUSTOMER", "ADMIN");
		if ("CUSTOMER".equals(callerRole)) {
			if (callerUserId == null) {
				throw new UnauthorizedException("Missing user identity");
			}
			request.setUserId(callerUserId);
		}
		return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(request));
	}

	@PostMapping("/{orderId}/retry-payment")
	public ResponseEntity<OrderResponse> retryPayment(
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId) {
		requireRole(callerRole, "CUSTOMER", "ADMIN");
		return ResponseEntity.ok(orderService.retryPaymentForOrder(orderId, callerRole, callerUserId));
	}

	@PutMapping("/{orderId}/status")
	public ResponseEntity<OrderResponse> updateOrderStatus(
			@PathVariable Long orderId,
			@Valid @RequestBody OrderStatusUpdateRequest request,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId,
			@RequestHeader(value = "X-Internal-Service", required = false) String internalHeader) {
		boolean isInternal = internalSecret != null && !internalSecret.isBlank()
				&& internalSecret.equals(internalHeader);
		if (!isInternal) {
			requireRole(callerRole, "RESTAURANT", "DELIVERY_PARTNER", "ADMIN");
		}
		return ResponseEntity.ok(orderService.updateOrderStatusForCaller(
				orderId, request, callerRole, callerUserId, callerRestaurantId, isInternal));
	}

	private void requireAuthenticated(String callerRole) {
		if (callerRole == null || callerRole.isBlank()) {
			throw new UnauthorizedException("Authentication required");
		}
	}

	private void requireRole(String callerRole, String... allowedRoles) {
		requireAuthenticated(callerRole);
		for (String role : allowedRoles) {
			if (role.equals(callerRole)) {
				return;
			}
		}
		throw new ForbiddenException("Forbidden: insufficient role permissions");
	}
}
