package com.quickbite.restaurantservice.dto;

public class RestaurantResponse {

	private Long restaurantId;
	private String name;
	private String location;
	private Long ownerUserId;

	public RestaurantResponse() {
	}

	public RestaurantResponse(Long restaurantId, String name, String location) {
		this(restaurantId, name, location, null);
	}

	public RestaurantResponse(Long restaurantId, String name, String location, Long ownerUserId) {
		this.restaurantId = restaurantId;
		this.name = name;
		this.location = location;
		this.ownerUserId = ownerUserId;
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

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public Long getOwnerUserId() {
		return ownerUserId;
	}

	public void setOwnerUserId(Long ownerUserId) {
		this.ownerUserId = ownerUserId;
	}
}
