package com.quickbite.authservice.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "restaurant-service")
public interface RestaurantClient {

	record RemoteRestaurantDto(Long restaurantId, String name, String location, Long ownerUserId) {
	}

	record CreateRemoteRestaurantRequest(String name, String location) {
	}

	@GetMapping("/api/restaurants")
	List<RemoteRestaurantDto> listRestaurants();

	@GetMapping("/api/restaurants/{restaurantId}")
	RemoteRestaurantDto getRestaurant(@PathVariable("restaurantId") Long restaurantId);

	@PostMapping("/api/restaurants")
	RemoteRestaurantDto createRestaurant(
			@RequestBody CreateRemoteRestaurantRequest request,
			@RequestHeader("X-Auth-User-Id") Long ownerUserId,
			@RequestHeader("X-Auth-Role") String role);

	@DeleteMapping("/api/restaurants/{restaurantId}")
	void deleteRestaurant(
			@PathVariable("restaurantId") Long restaurantId,
			@RequestHeader("X-Auth-Role") String role);
}
