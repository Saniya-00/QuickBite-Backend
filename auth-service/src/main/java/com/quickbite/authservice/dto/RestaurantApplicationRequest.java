package com.quickbite.authservice.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class RestaurantApplicationRequest {

	@NotBlank(message = "Restaurant name is required")
	@Size(max = 150)
	private String restaurantName;

	@NotBlank(message = "Owner full name is required")
	@Size(max = 120)
	private String ownerFullName;

	@NotBlank(message = "Registered email is required")
	@Email(message = "Please enter a valid email address")
	private String email;

	@NotBlank(message = "Contact number is required")
	@Size(min = 7, max = 20)
	private String phone;

	@NotBlank(message = "Restaurant address is required")
	@Size(max = 255)
	private String address;

	@NotBlank(message = "City is required")
	@Size(max = 100)
	private String city;

	@NotBlank(message = "Postal code is required")
	@Size(max = 20)
	private String postalCode;

	@NotBlank(message = "Cuisine type is required")
	@Size(max = 100)
	private String cuisineType;

	@NotBlank(message = "Business registration ID is required")
	@Size(max = 80)
	private String businessRegistrationId;

	@NotBlank(message = "Food licence number is required")
	@Size(max = 80)
	private String foodLicenseNumber;

	@NotBlank(message = "Restaurant description is required")
	@Size(min = 10, max = 2000)
	private String description;

	private String logoDataUrl;

	private String logoFileName;

	@NotEmpty(message = "At least one supporting document is required")
	@Valid
	private List<DocumentUploadDto> documents;

	public String getRestaurantName() {
		return restaurantName;
	}

	public void setRestaurantName(String restaurantName) {
		this.restaurantName = restaurantName;
	}

	public String getOwnerFullName() {
		return ownerFullName;
	}

	public void setOwnerFullName(String ownerFullName) {
		this.ownerFullName = ownerFullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(String postalCode) {
		this.postalCode = postalCode;
	}

	public String getCuisineType() {
		return cuisineType;
	}

	public void setCuisineType(String cuisineType) {
		this.cuisineType = cuisineType;
	}

	public String getBusinessRegistrationId() {
		return businessRegistrationId;
	}

	public void setBusinessRegistrationId(String businessRegistrationId) {
		this.businessRegistrationId = businessRegistrationId;
	}

	public String getFoodLicenseNumber() {
		return foodLicenseNumber;
	}

	public void setFoodLicenseNumber(String foodLicenseNumber) {
		this.foodLicenseNumber = foodLicenseNumber;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getLogoDataUrl() {
		return logoDataUrl;
	}

	public void setLogoDataUrl(String logoDataUrl) {
		this.logoDataUrl = logoDataUrl;
	}

	public String getLogoFileName() {
		return logoFileName;
	}

	public void setLogoFileName(String logoFileName) {
		this.logoFileName = logoFileName;
	}

	public List<DocumentUploadDto> getDocuments() {
		return documents;
	}

	public void setDocuments(List<DocumentUploadDto> documents) {
		this.documents = documents;
	}
}

