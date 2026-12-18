package com.ticketflow.aiassistantservice.mcp;

import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Configuration
@Profile({"mock", "mcp-real"})
public class StrictMcpConfig {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Bean
    public List<SyncToolSpecification> strictMcpTools(
            McpOperations.Events events,
            McpOperations.Bookings bookings) {

        return List.of(

            tool(
                "search_public_events",
                "Search public events",
                Map.of("keyword", Map.of(
                    "type", "string",
                    "minLength", 1,
                    "maxLength", 200
                )),
                List.of("keyword"),
                args -> events.searchPublicEvents(
                    (String) args.get("keyword"))
            ),

            tool(
                "get_public_event",
                "Get public event details",
                Map.of("eventId", Map.of(
                    "type", "integer",
                    "minimum", 1
                )),
                List.of("eventId"),
                args -> events.getPublicEvent(
                    ((Number) args.get("eventId")).longValue())
            ),

            tool(
                "get_my_bookings",
                "Get bookings of the linked customer",
                Map.of(),
                List.of(),
                args -> bookings.getMyBookings()
            ),

            tool(
                "get_booking_status",
                "Get status of an owned booking",
                Map.of("reference", Map.of(
                    "type", "string",
                    "minLength", 1,
                    "maxLength", 100
                )),
                List.of("reference"),
                args -> bookings.getBookingStatus(
                    (String) args.get("reference"))
            )
        );
    }

    private SyncToolSpecification tool(
            String name,
            String description,
            Map<String, Object> properties,
            List<String> required,
            Function<Map<String, Object>, Object> handler) {

        Map<String, Object> schema = Map.of(
            "type", "object",
            "properties", properties,
            "required", required,
            "additionalProperties", false
        );

        var definition = McpSchema.Tool.builder(name)
            .description(description)
            .inputSchema(schema)
            .annotations(
                McpSchema.ToolAnnotations.builder()
                    .readOnlyHint(true)
                    .destructiveHint(false)
                    .idempotentHint(true)
                    .build()
            )
            .build();

        return SyncToolSpecification.builder()
            .tool(definition)
            .callHandler((exchange, request) -> {
                try {
                    var args = request.arguments() == null
                        ? Map.<String, Object>of()
                        : request.arguments();

                    if (!properties.keySet()
                            .containsAll(args.keySet())) {
                        throw new IllegalArgumentException(
                            "Unexpected arguments");
                    }

                    if (!args.keySet().containsAll(required)) {
                        throw new IllegalArgumentException(
                            "Missing required arguments");
                    }

                                        if (args.containsKey("customerId")) {
                        throw new IllegalArgumentException(
                            "customerId is forbidden");
                    }

                    for (String key : required) {
                        Object value = args.get(key);

                        if (value == null) {
                            throw new IllegalArgumentException(
                                "Missing argument: " + key);
                        }

                        if (key.equals("keyword") ||
                            key.equals("reference")) {

                            int max = key.equals("keyword")
                                ? 200 : 100;

                            if (!(value instanceof String text)
                                || text.isBlank()
                                || text.length() > max) {

                                throw new IllegalArgumentException(
                                    "Invalid argument: " + key);
                            }
                        }

                        if (key.equals("eventId")) {
                            if (!(value instanceof Number)) {
                                throw new IllegalArgumentException(
                                    "Invalid eventId");
                            }

                            long eventId = new java.math.BigDecimal(
                                value.toString()).longValueExact();

                            if (eventId <= 0) {
                                throw new IllegalArgumentException(
                                    "Invalid eventId");
                            }
                        }
                    }

                    Object result = handler.apply(args);

                    return McpSchema.CallToolResult.builder()
                        .addTextContent(
                            mapper.writeValueAsString(result))
                        .isError(false)
                        .build();

                } catch (IllegalArgumentException |
                         IllegalStateException e) {

                    return McpSchema.CallToolResult.builder()
                        .addTextContent(e.getMessage())
                        .isError(true)
                        .build();

                } catch (Exception e) {

                    return McpSchema.CallToolResult.builder()
                        .addTextContent("Tool execution failed")
                        .isError(true)
                        .build();
                }
            })
            .build();
    }
}
