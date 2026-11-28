package com.quickbite.notificationservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.quickbite.notificationservice.dto.NotificationResponse;
import com.quickbite.notificationservice.entity.NotificationType;
import com.quickbite.notificationservice.exception.GlobalExceptionHandler;
import com.quickbite.notificationservice.service.NotificationService;

class NotificationControllerTest {

	private NotificationService notificationService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		notificationService = org.mockito.Mockito.mock(NotificationService.class);
		NotificationController controller = new NotificationController(notificationService);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(controller)
				.setControllerAdvice(new GlobalExceptionHandler())
				.setValidator(validator)
				.build();
	}

	@Test
	void healthReturnsUp() throws Exception {
		mockMvc.perform(get("/api/notifications/health"))
				.andExpect(status().isOk())
				.andExpect(content().string("UP"));
	}

	@Test
	void createRejectsRequestWithoutRecipient() throws Exception {
		mockMvc.perform(post("/api/notifications")
				.contentType("application/json")
				.content("""
						{"type":"GENERAL","title":"Notice","message":"A message"}
						"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void createReturnsCreatedNotification() throws Exception {
		when(notificationService.create(any())).thenReturn(new NotificationResponse(
				7L, 42L, 1001L, null, NotificationType.ORDER_PLACED, "Order placed",
				"Your order has been placed.", false, LocalDateTime.parse("2026-01-01T10:00:00")));

		mockMvc.perform(post("/api/notifications")
				.contentType("application/json")
				.content("""
						{"userId":42,"orderId":1001,"type":"ORDER_PLACED","title":"Order placed","message":"Your order has been placed."}
						"""))
				.andExpect(status().isCreated())
				.andExpect(content().json("""
						{"id":7,"userId":42,"orderId":1001,"restaurantId":null,"type":"ORDER_PLACED","title":"Order placed","message":"Your order has been placed.","read":false,"createdAt":"2026-01-01T10:00:00"}
						"""));
	}
}
