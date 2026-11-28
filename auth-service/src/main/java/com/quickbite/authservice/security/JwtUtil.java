package com.quickbite.authservice.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import com.quickbite.authservice.entity.Role;
import com.quickbite.authservice.entity.User;

@Component
public class JwtUtil {

	private final SecretKey signingKey;
	private final long expirationMs;

	public JwtUtil(
			@Value("${jwt.secret}") String secret,
			@Value("${jwt.expiration-ms}") long expirationMs) {
		this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.expirationMs = expirationMs;
	}

	public String generateToken(String email) {
		return generateToken(email, Role.CUSTOMER);
	}

	public String generateToken(String email, Role role) {
		Date issuedAt = new Date();
		Date expiry = new Date(issuedAt.getTime() + expirationMs);
		Role effectiveRole = role != null ? role : Role.CUSTOMER;
		return Jwts.builder()
				.subject(email)
				.claim("role", effectiveRole.name())
				.issuedAt(issuedAt)
				.expiration(expiry)
				.signWith(signingKey)
				.compact();
	}

	public String generateToken(User user) {
		Date issuedAt = new Date();
		Date expiry = new Date(issuedAt.getTime() + expirationMs);
		Role effectiveRole = user.getRole() != null ? user.getRole() : Role.CUSTOMER;
		var builder = Jwts.builder()
				.subject(user.getEmail())
				.claim("userId", user.getUserId())
				.claim("role", effectiveRole.name())
				.issuedAt(issuedAt)
				.expiration(expiry);
		if (user.getRestaurantId() != null) {
			builder.claim("restaurantId", user.getRestaurantId());
		}
		return builder.signWith(signingKey).compact();
	}

	public String extractEmail(String token) {
		return parseClaims(token).getSubject();
	}

	public String extractRole(String token) {
		Object roleClaim = parseClaims(token).get("role");
		return roleClaim != null ? roleClaim.toString() : Role.CUSTOMER.name();
	}

	public boolean isTokenValid(String token) {
		try {
			Claims claims = parseClaims(token);
			return claims.getExpiration().after(new Date());
		} catch (JwtException | IllegalArgumentException ex) {
			return false;
		}
	}

	private Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
