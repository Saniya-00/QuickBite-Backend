package com.quickbite.authservice.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.quickbite.authservice.entity.ApprovalStatus;
import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;
import com.quickbite.authservice.repository.UserRepository;

@Component
public class DeliveryRiderSeeder implements CommandLineRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public DeliveryRiderSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		userRepository.findByEmail("rider.alex@quickbite.io").ifPresent(alex -> {
			if (alex.getServiceZone() == null || alex.getServiceZone().isBlank()) {
				alex.setServiceZone("Indiranagar & Koramangala");
				userRepository.save(alex);
			}
		});

		seedRiderIfAbsent(
				"rider.priya@quickbite.io",
				"Priya Nair",
				"+919880112233",
				"Ather 450X - KA-03-QB-712",
				"MG Road & Ulsoor",
				"KA03-2024-8821");

		seedRiderIfAbsent(
				"rider.karthik@quickbite.io",
				"Karthik Reddy",
				"+919880445566",
				"Honda Activa 6G - KA-05-QB-908",
				"HSR Layout & BTM",
				"KA05-2023-4490");
	}

	private void seedRiderIfAbsent(
			String email,
			String fullName,
			String phone,
			String vehicleInfo,
			String serviceZone,
			String licenseNumber) {
		if (userRepository.findByEmail(email).isPresent()) {
			return;
		}
		User rider = new User(email, passwordEncoder.encode("password123"), Role.DELIVERY_PARTNER);
		rider.setApprovalStatus(ApprovalStatus.APPROVED);
		rider.setActive(true);
		rider.setAvailable(true);
		rider.setFullName(fullName);
		rider.setPhone(phone);
		rider.setVehicleInfo(vehicleInfo);
		rider.setServiceZone(serviceZone);
		rider.setLicenseNumber(licenseNumber);
		userRepository.save(rider);
	}
}
