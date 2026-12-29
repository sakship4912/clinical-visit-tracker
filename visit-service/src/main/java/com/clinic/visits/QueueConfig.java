package com.clinic.visits;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The audit service declares the same queue, so events are kept whichever service starts first. */
@Configuration
public class QueueConfig {
    public static final String EXCHANGE = "visit.events";
    public static final String ROUTING_KEY = "visit.changed";
    public static final String QUEUE = "audit.visits";
    public static final String DEAD_LETTER_QUEUE = "audit.visits.dlq";

    @Bean
    DirectExchange visitEvents() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    Queue auditQueue() {
        return QueueBuilder.durable(QUEUE).deadLetterExchange("").deadLetterRoutingKey(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Binding auditBinding(Queue auditQueue, DirectExchange visitEvents) {
        return BindingBuilder.bind(auditQueue).to(visitEvents).with(ROUTING_KEY);
    }
}
