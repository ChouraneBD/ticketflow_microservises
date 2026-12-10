package com.ticketflow.bookingservice.dto.response;

import org.springframework.data.domain.Page;

public record PageResponse<T>(java.util.List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
