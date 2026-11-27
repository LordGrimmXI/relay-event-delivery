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
class StatsRepositoryTest {

    @Autowired
    private StatsRepository stats;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aNewPendingDeliveryRaisesThePendingCountByOne() {
        long before = stats.countDeliveriesByStatus().getOrDefault("PENDING", 0L);

        createPendingDelivery();

        long after = stats.countDeliveriesByStatus().getOrDefault("PENDING", 0L);
        assertThat(after).isEqualTo(before + 1);
    }

    @SuppressWarnings("null")
    private long createPendingDelivery() {
        String suffix = UUID.randomUUID().toString();

        String eventSql = """
                INSERT INTO events (event_type, idempotency_key, payload)
                VALUES ('stats.test', ?, '{}'::jsonb)
                RETURNING id
                """;
        Long eventId = jdbc.queryForObject(eventSql, Long.class, "stats-" + suffix);

        String destinationSql = """
                INSERT INTO destinations (name, url)
                VALUES (?, 'https://example.com/hook')
                RETURNING id
                """;
        Long destinationId = jdbc.queryForObject(destinationSql, Long.class, "dest-" + suffix);

        String deliverySql = """
                INSERT INTO deliveries (event_id, destination_id)
                VALUES (?, ?)
                RETURNING id
                """;
        return jdbc.queryForObject(deliverySql, Long.class, eventId, destinationId);
    }
}