package com.ticketflow.aiassistantservice.mcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
@Profile("mock & !mcp-real")
public class PublicEventTools implements McpOperations.Events {

    public record EventDto(Long id, String name) {}

    private final List<EventDto> events = List.of(
            new EventDto(1L, "Concert Casablanca"),
            new EventDto(2L, "Festival Rabat"),
            new EventDto(3L, "Conference Java")
    );

    public List<EventDto> searchPublicEvents(
            @McpToolParam(
                    description = "Event keyword",
                    required = true
            ) String keyword) {

        return events.stream()
                .filter(event -> event.name()
                        .toLowerCase(Locale.ROOT)
                        .contains(keyword.toLowerCase(Locale.ROOT)))
                .toList();
    }

    public EventDto getPublicEvent(
            @McpToolParam(
                    description = "Event ID",
                    required = true
            ) Long eventId) {

        return events.stream()
                .filter(event -> event.id().equals(eventId))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Event not found"));
    }
}
