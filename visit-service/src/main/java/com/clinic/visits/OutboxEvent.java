package com.clinic.visits;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String payload;
    private Instant publishedAt;

    protected OutboxEvent() { }

    public OutboxEvent(String payload) { this.payload = payload; }

    public String getPayload() { return payload; }
    public Instant getPublishedAt() { return publishedAt; }
    public void markPublished(Instant when) { this.publishedAt = when; }
}
