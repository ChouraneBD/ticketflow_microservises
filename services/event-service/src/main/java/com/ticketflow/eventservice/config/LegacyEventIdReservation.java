package com.ticketflow.eventservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LegacyEventIdReservation implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public LegacyEventIdReservation(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        jdbc.queryForObject("""
                SELECT setval(pg_get_serial_sequence('events', 'id'),
                    GREATEST(COALESCE((SELECT MAX(id) FROM event), 0),
                             COALESCE((SELECT MAX(id) FROM events), 0), 1),
                    EXISTS (SELECT 1 FROM event) OR EXISTS (SELECT 1 FROM events))
                """, Long.class);
    }
}
