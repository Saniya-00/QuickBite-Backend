package com.quickbite.restaurantservice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.restaurantservice.client.OrderClient;
import com.quickbite.restaurantservice.dto.MenuItemRequest;
import com.quickbite.restaurantservice.dto.MenuItemResponse;
import com.quickbite.restaurantservice.dto.OrderDecisionResponse;
import com.quickbite.restaurantservice.dto.OrderStatusUpdateRequest;
import com.quickbite.restaurantservice.dto.RestaurantRequest;
import com.quickbite.restaurantservice.dto.RestaurantResponse;
import com.quickbite.restaurantservice.entity.MenuItem;
import com.quickbite.restaurantservice.entity.Restaurant;
import com.quickbite.restaurantservice.exception.ResourceNotFoundException;
import com.quickbite.restaurantservice.repository.MenuItemRepository;
import com.quickbite.restaurantservice.repository.RestaurantRepository;

@Service
public class RestaurantService {

	private final RestaurantRepository restaurantRepository;
	private final MenuItemRepository menuItemRepository;
	private final OrderClient orderClient;

	public RestaurantService(RestaurantRepository restaurantRepository, MenuItemRepository menuItemRepository,
			OrderClient orderClient) {
		this.restaurantRepository = restaurantRepository;
		this.menuItemRepository = menuItemRepository;
		this.orderClient = orderClient;
	}

	public List<RestaurantResponse> listRestaurants() {
		return restaurantRepository.findAll().stream().map(this::toRestaurantResponse).toList();
	}

	public RestaurantResponse getRestaurant(Long restaurantId) {
		return toRestaurantResponse(findRestaurant(restaurantId));
	}

	@Transactional
	public RestaurantResponse createRestaurant(RestaurantRequest request) {
		Restaurant saved = restaurantRepository.save(new Restaurant(request.getName().trim(), request.getLocation().trim()));
		return toRestaurantResponse(saved);
	}

	@Transactional
	public RestaurantResponse updateRestaurant(Long restaurantId, RestaurantRequest request) {
		Restaurant restaurant = findRestaurant(restaurantId);
		restaurant.setName(request.getName().trim());
		restaurant.setLocation(request.getLocation().trim());
		return toRestaurantResponse(restaurantRepository.save(restaurant));
	}

	@Transactional
	public void deleteRestaurant(Long restaurantId) {
		findRestaurant(restaurantId);
		menuItemRepository.deleteByRestaurantRestaurantId(restaurantId);
		restaurantRepository.deleteById(restaurantId);
	}

	@Transactional(readOnly = true)
	public List<MenuItemResponse> listMenu(Long restaurantId) {
		findRestaurant(restaurantId);
		return menuItemRepository.findByRestaurantRestaurantId(restaurantId).stream()
				.map(this::toMenuItemResponse)
				.toList();
	}

	@Transactional
	public MenuItemResponse addMenuItem(Long restaurantId, MenuItemRequest request) {
		Restaurant restaurant = findRestaurant(restaurantId);
		MenuItem saved = menuItemRepository.save(new MenuItem(restaurant, request.getName().trim(), request.getPrice()));
		return toMenuItemResponse(saved);
	}

	@Transactional
	public MenuItemResponse updateMenuItem(Long restaurantId, Long menuItemId, MenuItemRequest request) {
		findRestaurant(restaurantId);
		MenuItem item = menuItemRepository.findByMenuItemIdAndRestaurantRestaurantId(menuItemId, restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));
		item.setName(request.getName().trim());
		item.setPrice(request.getPrice());
		return toMenuItemResponse(menuItemRepository.save(item));
	}

	@Transactional
	public void deleteMenuItem(Long restaurantId, Long menuItemId) {
		findRestaurant(restaurantId);
		MenuItem item = menuItemRepository.findByMenuItemIdAndRestaurantRestaurantId(menuItemId, restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));
		menuItemRepository.delete(item);
	}

	public OrderDecisionResponse acceptOrder(Long restaurantId, Long orderId) {
		findRestaurant(restaurantId);
		orderClient.updateOrderStatus(orderId, new OrderStatusUpdateRequest("ACCEPTED"));
		return new OrderDecisionResponse(orderId, restaurantId, "ACCEPTED");
	}

	public OrderDecisionResponse rejectOrder(Long restaurantId, Long orderId) {
		findRestaurant(restaurantId);
		orderClient.updateOrderStatus(orderId, new OrderStatusUpdateRequest("REJECTED"));
		return new OrderDecisionResponse(orderId, restaurantId, "REJECTED");
	}

	private Restaurant findRestaurant(Long restaurantId) {
		return restaurantRepository.findById(restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
	}

	private RestaurantResponse toRestaurantResponse(Restaurant restaurant) {
		return new RestaurantResponse(restaurant.getRestaurantId(), restaurant.getName(), restaurant.getLocation());
	}

	private MenuItemResponse toMenuItemResponse(MenuItem item) {
		return new MenuItemResponse(
				item.getMenuItemId(),
				item.getRestaurant().getRestaurantId(),
				item.getName(),
				item.getPrice());
	}
}
