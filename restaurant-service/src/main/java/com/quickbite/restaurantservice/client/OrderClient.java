package com.quickbite.restaurantservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.quickbite.restaurantservice.dto.OrderStatusUpdateRequest;

@FeignClient(name = "order-service")
public interface OrderClient {

	@PutMapping("/api/orders/{orderId}/status")
	void updateOrderStatus(@PathVariable("orderId") Long orderId, @RequestBody OrderStatusUpdateRequest request);
}