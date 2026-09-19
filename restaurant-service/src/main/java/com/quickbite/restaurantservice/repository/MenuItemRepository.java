package com.quickbite.restaurantservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.restaurantservice.entity.MenuItem;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

	List<MenuItem> findByRestaurantRestaurantId(Long restaurantId);

	Optional<MenuItem> findByMenuItemIdAndRestaurantRestaurantId(Long menuItemId, Long restaurantId);

	void deleteByRestaurantRestaurantId(Long restaurantId);
}
