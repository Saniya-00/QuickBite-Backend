package com.quickbite.restaurantservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import feign.RequestInterceptor;

@Configuration
public class FeignInternalConfig {

	@Bean
	public RequestInterceptor internalServiceInterceptor(@Value("${jwt.secret:}") String jwtSecret) {
		return template -> {
			if (jwtSecret != null && !jwtSecret.isBlank()) {
				template.header("X-Internal-Service", jwtSecret);
			}
		};
	}
}

