package com.quickbite.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.quickbite.orderservice.dto.PaymentSuccessEvent;

@Component
public class PaymentSuccessEventListener {

	private static final Logger LOGGER = LoggerFactory.getLogger(PaymentSuccessEventListener.class);

	private final OrderPaymentStateService orderPaymentStateService;

	public PaymentSuccessEventListener(OrderPaymentStateService orderPaymentStateService) {
		this.orderPaymentStateService = orderPaymentStateService;
	}

	@RetryableTopic(
			attempts = "4",
			backOff = @BackOff(delay = 1000, multiplier = 2.0),
			retryTopicSuffix = ".order-retry",
			dltTopicSuffix = ".order-dlq")
	@KafkaListener(
			topics = "${quickbite.kafka.payment-success-topic}",
			groupId = "${spring.kafka.consumer.group-id}")
	public void consume(PaymentSuccessEvent event) {
		if (event.getEventId() == null || event.getOrderId() == null) {
			throw new IllegalArgumentException("Payment success event must include eventId and orderId");
		}
		orderPaymentStateService.confirmPaymentFromEvent(event.getOrderId());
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
