package com.quickbite.paymentservice.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import com.quickbite.paymentservice.dto.PaymentSuccessEvent;
import com.quickbite.paymentservice.entity.PaymentOutboxEvent;
import com.quickbite.paymentservice.repository.PaymentOutboxRepository;

@ExtendWith(MockitoExtension.class)
class PaymentOutboxPublisherTest {

	@Mock
	private PaymentOutboxRepository outboxRepository;

	@Mock
	private KafkaTemplate<String, PaymentSuccessEvent> kafkaTemplate;

	@Test
	void marksOutboxEventPublishedOnlyAfterBrokerAcknowledgement() {
		PaymentOutboxEvent event = event();
		when(outboxRepository.findTop100ByPublishedAtIsNullOrderByOccurredAtAsc()).thenReturn(List.of(event));
		when(kafkaTemplate.send(eq("quickbite.payment.success.v1"), eq("event-1"),
				any(PaymentSuccessEvent.class))).thenReturn(CompletableFuture.completedFuture(null));

		publisher().publishPendingEvents();

		assertNotNull(event.getPublishedAt());
		verify(outboxRepository).save(event);
	}

	@Test
	void keepsOutboxEventPendingWhenBrokerSendFails() {
		PaymentOutboxEvent event = event();
		when(outboxRepository.findTop100ByPublishedAtIsNullOrderByOccurredAtAsc()).thenReturn(List.of(event));
		when(kafkaTemplate.send(eq("quickbite.payment.success.v1"), eq("event-1"),
				any(PaymentSuccessEvent.class)))
				.thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")));

		publisher().publishPendingEvents();

		assertNull(event.getPublishedAt());
		verify(outboxRepository, never()).save(event);
	}

	private PaymentOutboxPublisher publisher() {
		return new PaymentOutboxPublisher(
				outboxRepository,
				kafkaTemplate,
				"quickbite.payment.success.v1",
				Duration.ofSeconds(1));
	}

	private PaymentOutboxEvent event() {
		return new PaymentOutboxEvent(
				"event-1",
				7L,
				301L,
				42L,
				9L,
				new BigDecimal("25.00"),
				Instant.parse("2026-01-01T10:00:00Z"));
	}
}
