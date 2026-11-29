package com.quickbite.authservice.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.repository.UserRepository;

@Component
public class DefaultAccountSeeder implements CommandLineRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public DefaultAccountSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		seedIfAbsent("customer@quickbite.io", Role.CUSTOMER, "QuickBite Customer", null, null);
		seedIfAbsent("chef.bistro@quickbite.io", Role.RESTAURANT, "Bistro Partner", 1L, "The Grand Spice Bazaar");
		seedIfAbsent("rider.alex@quickbite.io", Role.DELIVERY_PARTNER, "Alex Rivera", null, null);
		seedIfAbsent("admin@quickbite.io", Role.ADMIN, "QuickBite Admin", null, null);
	}

	private void seedIfAbsent(String email, Role role, String fullName, Long restaurantId, String businessName) {
		if (userRepository.findByEmail(email).isPresent()) {
			return;
		}
		User user = new User(email, passwordEncoder.encode("password123"), role);
		user.setApprovalStatus(ApprovalStatus.APPROVED);
		user.setActive(true);
		user.setAvailable(true);
		user.setFullName(fullName);
		user.setRestaurantId(restaurantId);
		if (businessName != null) {
			user.setBusinessName(businessName);
		}
		userRepository.save(user);
	}
}

