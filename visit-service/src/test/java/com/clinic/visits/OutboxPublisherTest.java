package com.clinic.visits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class OutboxPublisherTest {
    OutboxRepository outbox = mock(OutboxRepository.class);
    RabbitTemplate rabbit = mock(RabbitTemplate.class);
    OutboxPublisher publisher = new OutboxPublisher(outbox, rabbit, Clock.systemUTC());
    OutboxEvent event = new OutboxEvent("{}");

    @Test
    void marksAnEventAfterTheBrokerConfirmsIt() {
        when(outbox.findTop100ByPublishedAtIsNullOrderById()).thenReturn(List.of(event));
        publisher.publishPending();
        assertThat(event.getPublishedAt()).isNotNull();
        verify(outbox).save(event);
    }

    @Test
    void keepsTheEventWhenTheBrokerIsDown() {
        when(outbox.findTop100ByPublishedAtIsNullOrderById()).thenReturn(List.of(event));
        when(rabbit.invoke(any())).thenThrow(new AmqpException("down"));
        assertThatThrownBy(publisher::publishPending).isInstanceOf(AmqpException.class);
        assertThat(event.getPublishedAt()).isNull();
        verify(outbox, never()).save(any());
    }
}
