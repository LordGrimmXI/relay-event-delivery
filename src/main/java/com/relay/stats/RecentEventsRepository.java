package com.relay.stats;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RecentEventsRepository {

    private final JdbcTemplate jdbc;

    public RecentEventsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Newest events first. Events with no deliveries come back with all-zero counts.
    // The payload is deliberately not selected.
    public List<RecentEventSummary> findRecent(int limit) {
        String sql = """
                SELECT e.id, e.event_type, e.created_at,
                       COUNT(d.id) FILTER (WHERE d.status = 'PENDING') AS pending,
                       COUNT(d.id) FILTER (WHERE d.status = 'RUNNING') AS running,
                       COUNT(d.id) FILTER (WHERE d.status = 'DELIVERED') AS delivered,
                       COUNT(d.id) FILTER (WHERE d.status = 'PERMANENTLY_FAILED') AS permanently_failed
                FROM (
                    SELECT id, event_type, created_at
                    FROM events
                    ORDER BY id DESC
                    LIMIT ?
                ) e
                LEFT JOIN deliveries d ON d.event_id = e.id
                GROUP BY e.id, e.event_type, e.created_at
                ORDER BY e.id DESC
                """;

        return jdbc.query(
                sql,
                (rs, rowNum) -> new RecentEventSummary(
                        rs.getLong("id"),
                        rs.getString("event_type"),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                        rs.getLong("pending"),
                        rs.getLong("running"),
                        rs.getLong("delivered"),
                        rs.getLong("permanently_failed")
                ),
                limit
        );
    }
}