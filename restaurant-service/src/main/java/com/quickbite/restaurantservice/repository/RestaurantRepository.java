package com.quickbite.restaurantservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.restaurantservice.entity.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
}
