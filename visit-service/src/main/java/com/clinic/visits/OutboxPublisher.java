package com.clinic.visits;

import java.time.Clock;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sends saved events to RabbitMQ. An event is marked as published only after the broker confirms it.
 * A crash between the two sends it again, so delivery is "at least once" and the audit service ignores repeats.
 */
@Component
@ConditionalOnProperty("app.outbox-enabled")
public class OutboxPublisher {
    private static final long CONFIRM_TIMEOUT_MS = 5_000;

    private final OutboxRepository outbox;
    private final RabbitTemplate rabbit;
    private final Clock clock;

    public OutboxPublisher(OutboxRepository outbox, RabbitTemplate rabbit, Clock clock) {
        this.outbox = outbox;
        this.rabbit = rabbit;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 1_000)
    public void publishPending() {
        for (OutboxEvent event : outbox.findTop100ByPublishedAtIsNullOrderById()) {
            // Throws if RabbitMQ is down or doesn't confirm. The event stays pending and the next run retries it.
            rabbit.invoke(channel -> {
                channel.convertAndSend(QueueConfig.EXCHANGE, QueueConfig.ROUTING_KEY, event.getPayload());
                channel.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MS);
                return null;
            });
            event.markPublished(clock.instant());
            outbox.save(event);
        }
    }
}
