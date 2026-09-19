package com.quickbite.restaurantservice.dto;

import java.math.BigDecimal;

public class MenuItemResponse {

	private Long menuItemId;
	private Long restaurantId;
	private String name;
	private BigDecimal price;

	public MenuItemResponse() {
	}

	public MenuItemResponse(Long menuItemId, Long restaurantId, String name, BigDecimal price) {
		this.menuItemId = menuItemId;
		this.restaurantId = restaurantId;
		this.name = name;
		this.price = price;
	}

	public Long getMenuItemId() {
		return menuItemId;
	}

	public void setMenuItemId(Long menuItemId) {
		this.menuItemId = menuItemId;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}
}
