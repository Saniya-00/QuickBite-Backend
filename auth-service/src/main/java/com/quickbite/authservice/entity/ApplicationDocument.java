package com.quickbite.authservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "application_documents")
public class ApplicationDocument {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "document_id")
	private Long documentId;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id", nullable = false)
	private RestaurantApplication application;

	@Column(name = "file_name", nullable = false)
	private String fileName;

	@Column(name = "content_type", nullable = false)
	private String contentType;

	@Column(name = "file_size_bytes", nullable = false)
	private Long fileSizeBytes;

	@Column(name = "content_data_url", nullable = false, columnDefinition = "text")
	private String contentDataUrl;

	public Long getDocumentId() {
		return documentId;
	}

	public void setDocumentId(Long documentId) {
		this.documentId = documentId;
	}

	public RestaurantApplication getApplication() {
		return application;
	}

	public void setApplication(RestaurantApplication application) {
		this.application = application;
	}

	public String getFileName() {
		return fileName;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public String getContentType() {
		return contentType;
	}

	public void setContentType(String contentType) {
		this.contentType = contentType;
	}

	public Long getFileSizeBytes() {
		return fileSizeBytes;
	}

	public void setFileSizeBytes(Long fileSizeBytes) {
		this.fileSizeBytes = fileSizeBytes;
	}

	public String getContentDataUrl() {
		return contentDataUrl;
	}

	public void setContentDataUrl(String contentDataUrl) {
		this.contentDataUrl = contentDataUrl;
	}
}

