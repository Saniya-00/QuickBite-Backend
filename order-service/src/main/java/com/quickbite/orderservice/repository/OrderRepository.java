package com.quickbite.orderservice.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.orderservice.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

	List<Order> findByUserId(Long userId);

	List<Order> findByRestaurantId(Long restaurantId);

	List<Order> findByDeliveryPartnerId(Long deliveryPartnerId);

	List<Order> findByDeliveryPartnerIdAndStatusIn(Long deliveryPartnerId, Collection<String> statuses);

	List<Order> findByDeliveryPartnerIdIsNullAndStatusIn(Collection<String> statuses);
}
