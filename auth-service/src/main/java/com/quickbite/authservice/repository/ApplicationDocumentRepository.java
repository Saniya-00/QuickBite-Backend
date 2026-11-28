package com.quickbite.authservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.authservice.entity.ApplicationDocument;

public interface ApplicationDocumentRepository extends JpaRepository<ApplicationDocument, Long> {

	List<ApplicationDocument> findByApplicationApplicationId(Long applicationId);

	Optional<ApplicationDocument> findByDocumentIdAndApplicationApplicationId(Long documentId, Long applicationId);

	void deleteByApplicationApplicationId(Long applicationId);
}

