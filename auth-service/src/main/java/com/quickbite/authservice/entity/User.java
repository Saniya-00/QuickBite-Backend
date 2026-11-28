package com.quickbite.authservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "user_id")
	private Long userId;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false)
	private String password;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, columnDefinition = "varchar(32) default 'CUSTOMER'")
	private Role role = Role.CUSTOMER;

	@Enumerated(EnumType.STRING)
	@Column(name = "approval_status", nullable = false, columnDefinition = "varchar(32) default 'APPROVED'")
	private ApprovalStatus approvalStatus = ApprovalStatus.APPROVED;

	@Column(name = "full_name")
	private String fullName;

	private String phone;

	private String address;

	@Column(name = "business_name")
	private String businessName;

	@Column(name = "business_address")
	private String businessAddress;

	@Column(name = "vehicle_info")
	private String vehicleInfo;

	@Column(name = "restaurant_id")
	private Long restaurantId;

	@Column(nullable = false, columnDefinition = "boolean default true")
	private Boolean available = true;

	@Column(nullable = false, columnDefinition = "boolean default true")
	private Boolean active = true;

	@Column(name = "avatar_url", columnDefinition = "text")
	private String avatarUrl;

	@Column(name = "address_label")
	private String addressLabel;

	@Column(name = "delivery_instructions")
	private String deliveryInstructions;

	private String city;

	@Column(name = "cuisine_type")
	private String cuisineType;

	@Column(name = "fssai_license")
	private String fssaiLicense;

	@Column(name = "opening_hours")
	private String openingHours;

	@Column(name = "license_number")
	private String licenseNumber;

	@Column(name = "service_zone")
	private String serviceZone;

	@Column(name = "emergency_contact")
	private String emergencyContact;

	private String department;

	public User() {
	}

	public User(String email, String password) {
		this(email, password, Role.CUSTOMER);
	}

	public User(String email, String password, Role role) {
		this.email = email;
		this.password = password;
		this.role = role != null ? role : Role.CUSTOMER;
		this.approvalStatus = this.role == Role.CUSTOMER || this.role == Role.ADMIN
				? ApprovalStatus.APPROVED
				: ApprovalStatus.PENDING;
		this.available = true;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public Role getRole() {
		return role;
	}

	public void setRole(Role role) {
		this.role = role != null ? role : Role.CUSTOMER;
	}

	public ApprovalStatus getApprovalStatus() {
		return approvalStatus;
	}

	public void setApprovalStatus(ApprovalStatus approvalStatus) {
		this.approvalStatus = approvalStatus != null ? approvalStatus : ApprovalStatus.APPROVED;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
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

	public String getBusinessName() {
		return businessName;
	}

	public void setBusinessName(String businessName) {
		this.businessName = businessName;
	}

	public String getBusinessAddress() {
		return businessAddress;
	}

	public void setBusinessAddress(String businessAddress) {
		this.businessAddress = businessAddress;
	}

	public String getVehicleInfo() {
		return vehicleInfo;
	}

	public void setVehicleInfo(String vehicleInfo) {
		this.vehicleInfo = vehicleInfo;
	}

	public Long getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(Long restaurantId) {
		this.restaurantId = restaurantId;
	}

	public Boolean getAvailable() {
		return available;
	}

	public void setAvailable(Boolean available) {
		this.available = available != null ? available : true;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active != null ? active : true;
	}

	public String getAvatarUrl() {
		return avatarUrl;
	}

	public void setAvatarUrl(String avatarUrl) {
		this.avatarUrl = avatarUrl;
	}

	public String getAddressLabel() {
		return addressLabel;
	}

	public void setAddressLabel(String addressLabel) {
		this.addressLabel = addressLabel;
	}

	public String getDeliveryInstructions() {
		return deliveryInstructions;
	}

	public void setDeliveryInstructions(String deliveryInstructions) {
		this.deliveryInstructions = deliveryInstructions;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getCuisineType() {
		return cuisineType;
	}

	public void setCuisineType(String cuisineType) {
		this.cuisineType = cuisineType;
	}

	public String getFssaiLicense() {
		return fssaiLicense;
	}

	public void setFssaiLicense(String fssaiLicense) {
		this.fssaiLicense = fssaiLicense;
	}

	public String getOpeningHours() {
		return openingHours;
	}

	public void setOpeningHours(String openingHours) {
		this.openingHours = openingHours;
	}

	public String getLicenseNumber() {
		return licenseNumber;
	}

	public void setLicenseNumber(String licenseNumber) {
		this.licenseNumber = licenseNumber;
	}

	public String getServiceZone() {
		return serviceZone;
	}

	public void setServiceZone(String serviceZone) {
		this.serviceZone = serviceZone;
	}

	public String getEmergencyContact() {
		return emergencyContact;
	}

	public void setEmergencyContact(String emergencyContact) {
		this.emergencyContact = emergencyContact;
	}

	public String getDepartment() {
		return department;
	}

	public void setDepartment(String department) {
		this.department = department;
	}
}
