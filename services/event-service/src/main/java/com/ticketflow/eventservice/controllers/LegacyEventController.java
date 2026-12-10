package com.ticketflow.eventservice.controllers;

import com.ticketflow.eventservice.exceptions.ResourceNotFoundException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class LegacyEventController {
    private static final String READ_EVENTS = """
            SELECT id, name FROM event
            UNION ALL SELECT id, title FROM events WHERE status = 'PUBLISHED'
            """;
    private final JdbcTemplate jdbc;

    public LegacyEventController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<LegacyEvent> list() {
        return jdbc.query(READ_EVENTS + " ORDER BY id",
                (rs, index) -> new LegacyEvent(rs.getLong("id"), rs.getString("name")));
    }

    @GetMapping("/{id}")
    public LegacyEvent get(@PathVariable long id) {
        return jdbc.query("SELECT id, name FROM (" + READ_EVENTS + ") entries WHERE id = ?",
                (rs, index) -> new LegacyEvent(rs.getLong("id"), rs.getString("name")), id)
                .stream().findFirst().orElseThrow(() -> new ResourceNotFoundException("Event", id));
    }

    public record LegacyEvent(long id, String name) {}
}
