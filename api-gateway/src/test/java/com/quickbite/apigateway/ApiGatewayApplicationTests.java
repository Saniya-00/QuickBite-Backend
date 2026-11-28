package com.quickbite.apigateway;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ApiGatewayApplicationTests {

	private static final List<String> EXPECTED_ROUTE_IDS = List.of(
			"auth-service",
			"restaurant-service",
			"order-service",
			"payment-service",
			"notification-service");

	@Autowired
	private RouteDefinitionLocator routeDefinitionLocator;

	@Test
	void contextLoads() {
	}

	@Test
	void allGatewayRoutesAreRegistered() {
		List<RouteDefinition> routeDefinitions = routeDefinitionLocator.getRouteDefinitions().collectList().block();

		assertThat(routeDefinitions).isNotNull();
		assertThat(routeDefinitions).hasSize(EXPECTED_ROUTE_IDS.size());

		assertThat(routeDefinitions.stream().map(RouteDefinition::getId).toList())
				.containsExactlyInAnyOrderElementsOf(EXPECTED_ROUTE_IDS);

		assertThat(routeDefinitions)
				.allSatisfy(route -> assertThat(route.getUri().toString()).isEqualTo("lb://" + route.getId()));
	}
}