package com.quickbite.paymentservice.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.quickbite.paymentservice.dto.PaymentSuccessEvent;
import com.quickbite.paymentservice.entity.PaymentOutboxEvent;
import com.quickbite.paymentservice.repository.PaymentOutboxRepository;

@Component
public class PaymentOutboxPublisher {

	private static final Logger LOGGER = LoggerFactory.getLogger(PaymentOutboxPublisher.class);

	private final PaymentOutboxRepository outboxRepository;
	private final KafkaTemplate<String, PaymentSuccessEvent> kafkaTemplate;
	private final String topic;
	private final Duration sendTimeout;

	public PaymentOutboxPublisher(
			PaymentOutboxRepository outboxRepository,
			KafkaTemplate<String, PaymentSuccessEvent> kafkaTemplate,
			@Value("${quickbite.kafka.payment-success-topic}") String topic,
			@Value("${quickbite.kafka.send-timeout}") Duration sendTimeout) {
		this.outboxRepository = outboxRepository;
		this.kafkaTemplate = kafkaTemplate;
		this.topic = topic;
		this.sendTimeout = sendTimeout;
	}

	@Scheduled(fixedDelayString = "${quickbite.kafka.outbox-poll-interval}")
	public void publishPendingEvents() {
		List<PaymentOutboxEvent> events = outboxRepository.findTop100ByPublishedAtIsNullOrderByOccurredAtAsc();
		for (PaymentOutboxEvent event : events) {
			try {
				kafkaTemplate.send(topic, event.getEventId(), event.toPaymentSuccessEvent())
						.get(sendTimeout.toMillis(), TimeUnit.MILLISECONDS);
			} catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				LOGGER.error("Interrupted while publishing payment event {}", event.getEventId(), ex);
				return;
			} catch (ExecutionException | TimeoutException ex) {
				LOGGER.warn("Payment event {} was not acknowledged; it will be retried", event.getEventId(), ex);
				continue;
			}

			event.setPublishedAt(Instant.now());
			outboxRepository.save(event);
		}
	}
}
