package com.ticketflow.aiassistantservice.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramUpdate(

        @JsonProperty("update_id")
        Long updateId,

        Message message
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(

            @JsonProperty("message_id")
            Long messageId,

            Chat chat,

            User from,

            String text
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Chat(
            Long id,
            String type
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record User(

            Long id,

            @JsonProperty("first_name")
            String firstName,

            String username
    ) {
    }
}