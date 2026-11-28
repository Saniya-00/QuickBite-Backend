package com.quickbite.authservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.authservice.entity.ApplicationStatus;
import com.quickbite.authservice.entity.RestaurantApplication;

public interface RestaurantApplicationRepository extends JpaRepository<RestaurantApplication, Long> {

	Optional<RestaurantApplication> findByEmail(String email);

	Optional<RestaurantApplication> findByPhone(String phone);

	Optional<RestaurantApplication> findByBusinessRegistrationId(String businessRegistrationId);

	Optional<RestaurantApplication> findByApplicationCodeAndEmail(String applicationCode, String email);

	Optional<RestaurantApplication> findByActivationTokenHash(String activationTokenHash);

	Optional<RestaurantApplication> findByRestaurantId(Long restaurantId);

	Optional<RestaurantApplication> findByUserId(Long userId);

	List<RestaurantApplication> findByStatusOrderByCreatedAtDesc(ApplicationStatus status);

	List<RestaurantApplication> findByResubmittedTrueOrderByUpdatedAtDesc();

	List<RestaurantApplication> findAllByOrderByCreatedAtDesc();
}
