package com.quickbite.paymentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.paymentservice.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}