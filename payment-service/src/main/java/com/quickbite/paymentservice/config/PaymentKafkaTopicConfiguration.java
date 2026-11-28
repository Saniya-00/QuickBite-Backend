package com.quickbite.paymentservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class PaymentKafkaTopicConfiguration {

	@Bean
	NewTopic paymentSuccessTopic(@Value("${quickbite.kafka.payment-success-topic}") String topic) {
		return TopicBuilder.name(topic).partitions(1).replicas(1).build();
	}
}
