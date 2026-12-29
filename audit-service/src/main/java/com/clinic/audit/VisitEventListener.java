package com.clinic.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class VisitEventListener {
    private final AuditRepository audit;
    private final ObjectMapper json;
    private final Clock clock;

    public VisitEventListener(AuditRepository audit, ObjectMapper json, Clock clock) {
        this.audit = audit;
        this.json = json;
        this.clock = clock;
    }

    /**
     * The same event can arrive twice, so a known eventId is skipped. If two copies arrive at the same moment,
     * the unique constraint on event_id rejects the second one, and its retry is then skipped here.
     */
    @RabbitListener(queues = QueueConfig.QUEUE)
    public void onVisitChanged(String message) throws JsonProcessingException {
        VisitEvent event = json.readValue(message, VisitEvent.class);
        if (!audit.existsByEventId(event.eventId())) {
            audit.save(new AuditEntry(event, clock.instant()));
        }
    }
}
