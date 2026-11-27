package com.relay.stats;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StatsRepository {

    private final JdbcTemplate jdbc;

    public StatsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Statuses with no rows are simply absent from the map.
    public Map<String, Long> countDeliveriesByStatus() {
        String sql = """
                SELECT status, COUNT(*) AS total
                FROM deliveries
                GROUP BY status
                """;

        Map<String, Long> counts = new LinkedHashMap<>();
        jdbc.query(sql, rs -> {
            counts.put(rs.getString("status"), rs.getLong("total"));
        });

        return counts;
    }
}