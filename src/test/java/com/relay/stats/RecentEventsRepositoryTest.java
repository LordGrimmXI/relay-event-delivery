package com.relay.stats;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.relay.support.PostgresTestConfig;

@SpringBootTest
@Import(PostgresTestConfig.class)
class RecentEventsRepositoryTest {

    @Autowired
    private RecentEventsRepository recentEvents;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void eventWithNoDeliveriesShowsAllZeros() {
        long eventId = createEvent();

        RecentEventSummary summary = find(eventId);

        assertThat(summary.eventType()).isEqualTo("recent.test");
        assertThat(summary.pending()).isZero();
        assertThat(summary.running()).isZero();
        assertThat(summary.delivered()).isZero();
        assertThat(summary.permanentlyFailed()).isZero();
    }

    @Test
    void deliveriesAreCountedByStatus() {
        long eventId = createEvent();
        createDelivery(eventId, "PENDING");
        createDelivery(eventId, "DELIVERED");
        createDelivery(eventId, "DELIVERED");
        createDelivery(eventId, "PERMANENTLY_FAILED");

        RecentEventSummary summary = find(eventId);

        assertThat(summary.pending()).isEqualTo(1);
        assertThat(summary.running()).isZero();
        assertThat(summary.delivered()).isEqualTo(2);
        assertThat(summary.permanentlyFailed()).isEqualTo(1);
    }

    private RecentEventSummary find(long eventId) {
        return recentEvents.findRecent(100).stream()
                .filter(s -> s.eventId() == eventId)
                .findFirst()
                .orElseThrow();
    }

    @SuppressWarnings("null")
    private long createEvent() {
        String sql = """
                INSERT INTO events (event_type, idempotency_key, payload)
                VALUES ('recent.test', ?, '{}'::jsonb)
                RETURNING id
                """;

        return jdbc.queryForObject(sql, Long.class, "recent-" + UUID.randomUUID());
    }

    @SuppressWarnings("null")
    private void createDelivery(long eventId, String status) {
        String destinationSql = """
                INSERT INTO destinations (name, url)
                VALUES (?, 'https://example.com/hook')
                RETURNING id
                """;
        Long destinationId = jdbc.queryForObject(
                destinationSql, Long.class, "dest-" + UUID.randomUUID());

        String deliverySql = """
                INSERT INTO deliveries (event_id, destination_id, status)
                VALUES (?, ?, ?)
                """;
        jdbc.update(deliverySql, eventId, destinationId, status);
    }
}