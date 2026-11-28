package com.quickbite.authservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.authservice.entity.AdminAuditLog;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

	List<AdminAuditLog> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

	List<AdminAuditLog> findAllByOrderByCreatedAtDesc();
}

