package com.quickbite.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class DocumentUploadDto {

	private Long documentId;

	@NotBlank
	private String fileName;

	@NotBlank
	private String contentType;

	@NotNull
	private Long fileSizeBytes;

	private String contentDataUrl;

	public DocumentUploadDto() {
	}

	public DocumentUploadDto(Long documentId, String fileName, String contentType, Long fileSizeBytes, String contentDataUrl) {
		this.documentId = documentId;
		this.fileName = fileName;
		this.contentType = contentType;
		this.fileSizeBytes = fileSizeBytes;
		this.contentDataUrl = contentDataUrl;
	}

	public Long getDocumentId() {
		return documentId;
	}

	public void setDocumentId(Long documentId) {
		this.documentId = documentId;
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

