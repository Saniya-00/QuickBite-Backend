package com.quickbite.restaurantservice.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.restaurantservice.dto.MenuItemRequest;
import com.quickbite.restaurantservice.dto.MenuItemResponse;
import com.quickbite.restaurantservice.dto.OrderDecisionResponse;
import com.quickbite.restaurantservice.dto.RestaurantRequest;
import com.quickbite.restaurantservice.dto.RestaurantResponse;
import com.quickbite.restaurantservice.exception.ForbiddenException;
import com.quickbite.restaurantservice.exception.UnauthorizedException;
import com.quickbite.restaurantservice.service.RestaurantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

	private final RestaurantService restaurantService;
	private final String internalSecret;

	public RestaurantController(RestaurantService restaurantService,
			@Value("${jwt.secret:}") String internalSecret) {
		this.restaurantService = restaurantService;
		this.internalSecret = internalSecret;
	}

	@GetMapping
	public ResponseEntity<List<RestaurantResponse>> listRestaurants() {
		return ResponseEntity.ok(restaurantService.listRestaurants());
	}

	@GetMapping("/{restaurantId}")
	public ResponseEntity<RestaurantResponse> getRestaurant(@PathVariable Long restaurantId) {
		return ResponseEntity.ok(restaurantService.getRestaurant(restaurantId));
	}

	@PostMapping
	public ResponseEntity<RestaurantResponse> createRestaurant(
			@Valid @RequestBody RestaurantRequest request,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Internal-Service", required = false) String internalHeader) {
		boolean isInternal = internalSecret != null && !internalSecret.isBlank()
				&& internalSecret.equals(internalHeader);
		if (!isInternal) {
			requireRestaurantOrAdmin(callerRole);
		}
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(restaurantService.createRestaurant(request, callerUserId));
	}

	@PutMapping("/{restaurantId}")
	public ResponseEntity<RestaurantResponse> updateRestaurant(
			@PathVariable Long restaurantId,
			@Valid @RequestBody RestaurantRequest request,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRestaurantOrAdmin(callerRole);
		return ResponseEntity.ok(restaurantService.updateRestaurant(
				restaurantId, request, callerUserId, callerRestaurantId, callerRole));
	}

	@DeleteMapping("/{restaurantId}")
	public ResponseEntity<Void> deleteRestaurant(
			@PathVariable Long restaurantId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId,
			@RequestHeader(value = "X-Internal-Service", required = false) String internalHeader) {
		boolean isInternal = internalSecret != null && !internalSecret.isBlank()
				&& internalSecret.equals(internalHeader);
		String effectiveRole = isInternal ? "ADMIN" : callerRole;
		if (!isInternal) {
			requireRestaurantOrAdmin(callerRole);
		}
		restaurantService.deleteRestaurant(restaurantId, callerUserId, callerRestaurantId, effectiveRole);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{restaurantId}/menu")
	public ResponseEntity<List<MenuItemResponse>> listMenu(@PathVariable Long restaurantId) {
		return ResponseEntity.ok(restaurantService.listMenu(restaurantId));
	}

	@PostMapping("/{restaurantId}/menu")
	public ResponseEntity<MenuItemResponse> addMenuItem(
			@PathVariable Long restaurantId,
			@Valid @RequestBody MenuItemRequest request,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRestaurantOrAdmin(callerRole);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(restaurantService.addMenuItem(restaurantId, request, callerUserId, callerRestaurantId, callerRole));
	}

	@PutMapping("/{restaurantId}/menu/{menuItemId}")
	public ResponseEntity<MenuItemResponse> updateMenuItem(
			@PathVariable Long restaurantId,
			@PathVariable Long menuItemId,
			@Valid @RequestBody MenuItemRequest request,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRestaurantOrAdmin(callerRole);
		return ResponseEntity.ok(restaurantService.updateMenuItem(
				restaurantId, menuItemId, request, callerUserId, callerRestaurantId, callerRole));
	}

	@DeleteMapping("/{restaurantId}/menu/{menuItemId}")
	public ResponseEntity<Void> deleteMenuItem(
			@PathVariable Long restaurantId,
			@PathVariable Long menuItemId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRestaurantOrAdmin(callerRole);
		restaurantService.deleteMenuItem(restaurantId, menuItemId, callerUserId, callerRestaurantId, callerRole);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{restaurantId}/orders/{orderId}/accept")
	public ResponseEntity<OrderDecisionResponse> acceptOrder(
			@PathVariable Long restaurantId,
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRestaurantOrAdmin(callerRole);
		return ResponseEntity.ok(restaurantService.acceptOrder(
				restaurantId, orderId, callerUserId, callerRestaurantId, callerRole));
	}

	@PostMapping("/{restaurantId}/orders/{orderId}/reject")
	public ResponseEntity<OrderDecisionResponse> rejectOrder(
			@PathVariable Long restaurantId,
			@PathVariable Long orderId,
			@RequestHeader(value = "X-Auth-Role", required = false) String callerRole,
			@RequestHeader(value = "X-Auth-User-Id", required = false) Long callerUserId,
			@RequestHeader(value = "X-Auth-Restaurant-Id", required = false) Long callerRestaurantId) {
		requireRestaurantOrAdmin(callerRole);
		return ResponseEntity.ok(restaurantService.rejectOrder(
				restaurantId, orderId, callerUserId, callerRestaurantId, callerRole));
	}

	private void requireRestaurantOrAdmin(String callerRole) {
		if (callerRole == null || callerRole.isBlank()) {
			throw new UnauthorizedException("Authentication required");
		}
		if (!"RESTAURANT".equals(callerRole) && !"ADMIN".equals(callerRole)) {
			throw new ForbiddenException("Forbidden: requires RESTAURANT or ADMIN role");
		}
	}
}
