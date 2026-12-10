package com.ticketflow.eventservice.dto.response;

import com.ticketflow.eventservice.entities.Category;

public record CategoryResponse(Long id, String name, String description) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
