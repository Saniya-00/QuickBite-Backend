package com.quickbite.authservice.service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.quickbite.authservice.dto.CaptchaResponse;
import com.quickbite.authservice.exception.InvalidCaptchaException;

@Service
public class CaptchaService {

	private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final int CODE_LENGTH = 5;
	private static final long TTL_SECONDS = 300;
	private static final String[] COLORS = { "#EA580C", "#0F172A", "#0D9488", "#9333EA", "#B91C1C" };

	private final SecureRandom random = new SecureRandom();
	private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<>();

	private record CaptchaEntry(String code, Instant expiresAt) {
	}

	public CaptchaResponse generateCaptcha() {
		cleanupExpired();

		StringBuilder codeBuilder = new StringBuilder(CODE_LENGTH);
		for (int i = 0; i < CODE_LENGTH; i++) {
			codeBuilder.append(CHARS.charAt(random.nextInt(CHARS.length())));
		}
		String code = codeBuilder.toString();
		String captchaId = UUID.randomUUID().toString();
		store.put(captchaId, new CaptchaEntry(code, Instant.now().plusSeconds(TTL_SECONDS)));

		String svg = buildSvg(code);
		String base64 = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
		return new CaptchaResponse(captchaId, "data:image/svg+xml;base64," + base64, TTL_SECONDS);
	}

	public void verifyCaptcha(String captchaId, String answer) {
		if (captchaId == null || captchaId.isBlank() || answer == null || answer.isBlank()) {
			throw new InvalidCaptchaException("CAPTCHA verification is required");
		}
		CaptchaEntry entry = store.remove(captchaId.trim());
		if (entry == null || Instant.now().isAfter(entry.expiresAt())) {
			throw new InvalidCaptchaException("CAPTCHA expired or invalid. Please refresh and try again.");
		}
		if (!entry.code().equalsIgnoreCase(answer.trim())) {
			throw new InvalidCaptchaException("Incorrect CAPTCHA code. Please try again.");
		}
	}

	private void cleanupExpired() {
		Instant now = Instant.now();
		store.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt()));
	}

	private String buildSvg(String code) {
		int width = 180;
		int height = 56;
		StringBuilder svg = new StringBuilder();
		svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(width)
				.append("\" height=\"").append(height).append("\" viewBox=\"0 0 ")
				.append(width).append(" ").append(height).append("\">");
		svg.append("<rect width=\"100%\" height=\"100%\" rx=\"12\" fill=\"#FFF7ED\"/>");

		// Interference lines
		for (int i = 0; i < 6; i++) {
			int x1 = random.nextInt(width);
			int y1 = random.nextInt(height);
			int x2 = random.nextInt(width);
			int y2 = random.nextInt(height);
			String stroke = COLORS[random.nextInt(COLORS.length)];
			svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
					.append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
					.append("\" stroke=\"").append(stroke)
					.append("\" stroke-opacity=\"0.28\" stroke-width=\"1.6\"/>");
		}

		// Noise dots
		for (int i = 0; i < 22; i++) {
			int cx = random.nextInt(width);
			int cy = random.nextInt(height);
			String fill = COLORS[random.nextInt(COLORS.length)];
			svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy)
					.append("\" r=\"1.4\" fill=\"").append(fill).append("\" fill-opacity=\"0.35\"/>");
		}

		// Distorted characters
		for (int i = 0; i < code.length(); i++) {
			char ch = code.charAt(i);
			int x = 22 + i * 31 + random.nextInt(5) - 2;
			int y = 37 + random.nextInt(7) - 3;
			int angle = random.nextInt(36) - 18;
			String color = COLORS[random.nextInt(COLORS.length)];
			svg.append("<text x=\"").append(x).append("\" y=\"").append(y)
					.append("\" fill=\"").append(color)
					.append("\" font-family=\"monospace, sans-serif\" font-size=\"26\" font-weight=\"900\"")
					.append(" transform=\"rotate(").append(angle).append(" ").append(x).append(" ").append(y).append(")\">")
					.append(ch).append("</text>");
		}

		svg.append("</svg>");
		return svg.toString();
	}
}

