package com.quickbite.authservice.dto;

public class CaptchaResponse {

	private String captchaId;
	private String imageDataUrl;
	private long expiresInSeconds;

	public CaptchaResponse() {
	}

	public CaptchaResponse(String captchaId, String imageDataUrl, long expiresInSeconds) {
		this.captchaId = captchaId;
		this.imageDataUrl = imageDataUrl;
		this.expiresInSeconds = expiresInSeconds;
	}

	public String getCaptchaId() {
		return captchaId;
	}

	public void setCaptchaId(String captchaId) {
		this.captchaId = captchaId;
	}

	public String getImageDataUrl() {
		return imageDataUrl;
	}

	public void setImageDataUrl(String imageDataUrl) {
		this.imageDataUrl = imageDataUrl;
	}

	public long getExpiresInSeconds() {
		return expiresInSeconds;
	}

	public void setExpiresInSeconds(long expiresInSeconds) {
		this.expiresInSeconds = expiresInSeconds;
	}
}

