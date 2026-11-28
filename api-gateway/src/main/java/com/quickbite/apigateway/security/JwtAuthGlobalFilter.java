package com.quickbite.apigateway.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Set;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

	private static final Set<String> VALID_ROLES = Set.of("CUSTOMER", "RESTAURANT", "DELIVERY_PARTNER", "ADMIN");
	private final SecretKey signingKey;

	public JwtAuthGlobalFilter(@Value("${jwt.secret}") String secret) {
		this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
	}

	@Override
	public int getOrder() {
		return -100;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		ServerHttpRequest request = exchange.getRequest();
		HttpMethod method = request.getMethod();
		String path = request.getURI().getPath();

		if (method == HttpMethod.OPTIONS || !path.startsWith("/api/")) {
			return chain.filter(exchange);
		}

		// Strip any client-supplied internal identity headers before forwarding
		ServerHttpRequest.Builder sanitized = request.mutate()
				.headers(headers -> {
					headers.remove("X-Auth-User-Id");
					headers.remove("X-Auth-Email");
					headers.remove("X-Auth-Role");
					headers.remove("X-Auth-Restaurant-Id");
					headers.remove("X-Internal-Service");
				});

		if (isPublicEndpoint(method, path)) {
			return chain.filter(exchange.mutate().request(sanitized.build()).build());
		}

		String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			return writeError(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
		}

		String token = authHeader.substring(7);
		Claims claims;
		try {
			claims = Jwts.parser()
					.verifyWith(signingKey)
					.build()
					.parseSignedClaims(token)
					.getPayload();
			if (claims.getExpiration() == null || claims.getExpiration().before(new Date())) {
				return writeError(exchange, HttpStatus.UNAUTHORIZED, "JWT token has expired");
			}
		} catch (JwtException | IllegalArgumentException ex) {
			return writeError(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired JWT token");
		}

		String email = claims.getSubject();
		String role = claims.get("role") != null ? claims.get("role").toString() : "";
		Object userIdObj = claims.get("userId");
		Object restaurantIdObj = claims.get("restaurantId");

		if (email == null || !VALID_ROLES.contains(role)) {
			return writeError(exchange, HttpStatus.UNAUTHORIZED, "Invalid JWT claims");
		}

		if (!isRoleAuthorized(method, path, role)) {
			return writeError(exchange, HttpStatus.FORBIDDEN, "Forbidden: insufficient role permissions");
		}

		sanitized.header("X-Auth-Email", email);
		sanitized.header("X-Auth-Role", role);
		if (userIdObj != null) {
			sanitized.header("X-Auth-User-Id", String.valueOf(userIdObj));
		}
		if (restaurantIdObj != null) {
			sanitized.header("X-Auth-Restaurant-Id", String.valueOf(restaurantIdObj));
		}

		return chain.filter(exchange.mutate().request(sanitized.build()).build());
	}

	private boolean isPublicEndpoint(HttpMethod method, String path) {
		if (method == HttpMethod.GET && (path.equals("/api/auth/captcha")
				|| path.equals("/api/auth/restaurant-applications/status")
				|| path.equals("/api/auth/activate/verify"))) {
			return true;
		}
		if (method == HttpMethod.POST && (path.equals("/api/auth/login")
				|| path.equals("/api/auth/register")
				|| path.equals("/api/auth/restaurant-applications")
				|| path.equals("/api/auth/activate"))) {
			return true;
		}
		if (method == HttpMethod.GET && path.startsWith("/api/restaurants")) {
			return true;
		}
		if (method == HttpMethod.GET && path.equals("/api/notifications/health")) {
			return true;
		}
		return false;
	}

	private boolean isRoleAuthorized(HttpMethod method, String path, String role) {
		if ("ADMIN".equals(role)) {
			return true;
		}
		if (path.startsWith("/api/auth/users")
				|| path.startsWith("/api/auth/restaurant-applications")
				|| path.startsWith("/api/auth/restaurants")
				|| path.startsWith("/api/auth/audit-logs")
				|| path.contains("/actuator")) {
			return false;
		}
		if (path.startsWith("/api/restaurants")) {
			return "RESTAURANT".equals(role);
		}
		if (path.equals("/api/orders") && method == HttpMethod.POST) {
			return "CUSTOMER".equals(role);
		}
		if (method == HttpMethod.POST && path.matches("^/api/orders/\\d+/retry-payment$")) {
			return "CUSTOMER".equals(role);
		}
		if (path.equals("/api/orders") && method == HttpMethod.GET) {
			return false;
		}
		if (path.startsWith("/api/orders/user/")) {
			return "CUSTOMER".equals(role);
		}
		if (path.startsWith("/api/orders/restaurant/")) {
			return "RESTAURANT".equals(role);
		}
		if (path.startsWith("/api/orders/delivery/")
				|| (method == HttpMethod.POST && path.matches("^/api/orders/\\d+/(assign|release)$"))) {
			return "DELIVERY_PARTNER".equals(role);
		}
		if (method == HttpMethod.PUT && path.matches("^/api/orders/\\d+/status$")) {
			return "RESTAURANT".equals(role) || "DELIVERY_PARTNER".equals(role);
		}
		if (path.equals("/api/payments") && method == HttpMethod.POST) {
			return "CUSTOMER".equals(role);
		}
		if (path.equals("/api/payments") && method == HttpMethod.GET) {
			return false;
		}
		if (path.startsWith("/api/notifications/restaurant/")) {
			return "RESTAURANT".equals(role);
		}
		return true;
	}

	private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
		exchange.getResponse().setStatusCode(status);
		exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
		byte[] bytes = ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
		return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
	}
}

