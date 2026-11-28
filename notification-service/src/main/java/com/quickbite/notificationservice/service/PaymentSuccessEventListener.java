package com.quickbite.notificationservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.quickbite.notificationservice.dto.PaymentSuccessEvent;

@Component
public class PaymentSuccessEventListener {

	private static final Logger LOGGER = LoggerFactory.getLogger(PaymentSuccessEventListener.class);

	private final NotificationService notificationService;

	public PaymentSuccessEventListener(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@RetryableTopic(
			attempts = "4",
			backOff = @BackOff(delay = 1000, multiplier = 2.0),
			retryTopicSuffix = ".notification-retry",
			dltTopicSuffix = ".dlq")
	@KafkaListener(
			topics = "${quickbite.kafka.payment-success-topic}",
			groupId = "${spring.kafka.consumer.group-id}")
	public void consume(PaymentSuccessEvent event) {
		notificationService.processPaymentSuccess(event);
	}

	@DltHandler
	public void handleDeadLetter(
			PaymentSuccessEvent event,
			@Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
			@Header(name = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String reason) {
		LOGGER.error("Payment event {} reached dead-letter topic {}: {}",
				event.getEventId(), topic, reason);
	}
}
