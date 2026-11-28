package com.quickbite.orderservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import feign.Retryer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

@Configuration
public class FeignCircuitBreakerConfiguration {

	private static final Logger LOGGER = LoggerFactory.getLogger(FeignCircuitBreakerConfiguration.class);

	@Bean
	CircuitBreakerNameResolver circuitBreakerNameResolver() {
		return (feignClientName, target, method) -> "payment-service".equals(feignClientName)
				? "paymentService"
				: feignClientName + method.getName();
	}

	@Bean
	Retryer feignRetryer() {
		// Prevent duplicate Feign retries from delaying fail-fast circuit-breaker handling
		return Retryer.NEVER_RETRY;
	}

	@Bean
	SmartInitializingSingleton circuitBreakerLoggingRegistrar(CircuitBreakerRegistry registry) {
		return () -> {
			registry.getAllCircuitBreakers().forEach(this::attachLogging);
			registry.getEventPublisher().onEntryAdded(event -> attachLogging(event.getAddedEntry()));
		};
	}

	private void attachLogging(CircuitBreaker cb) {
		cb.getEventPublisher().onStateTransition(event -> LOGGER.warn(
				"CircuitBreaker '{}' state transition: {} -> {} (failureRate={}%)",
				event.getCircuitBreakerName(),
				event.getStateTransition().getFromState(),
				event.getStateTransition().getToState(),
				cb.getMetrics().getFailureRate()));
		cb.getEventPublisher().onCallNotPermitted(event -> LOGGER.warn(
				"CircuitBreaker '{}' rejected call fast while in {} state",
				event.getCircuitBreakerName(),
				cb.getState()));
	}
}
