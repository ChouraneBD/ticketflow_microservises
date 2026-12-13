package com.ticketflow.event_service.repositories;

import com.ticketflow.event_service.dto.EventSearchCriteria;
import com.ticketflow.event_service.entities.Event;
import com.ticketflow.event_service.entities.EventStatus;
import com.ticketflow.event_service.entities.TicketTier;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class EventSpecification {

    private EventSpecification() {
    }

    public static Specification<Event> publicSearch(EventSearchCriteria criteria) {
        return (root, query, cb) -> {
            if (query != null) {
                query.distinct(true);
            }

            List<Predicate> predicates = new ArrayList<>();

            // Mandatory rule: only PUBLISHED events are visible in the public catalog
            predicates.add(cb.equal(root.get("status"), EventStatus.PUBLISHED));

            if (criteria == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            if (criteria.keyword() != null && !criteria.keyword().isBlank()) {
                String pattern = "%" + criteria.keyword().trim().toLowerCase() + "%";
                Predicate titleMatch = cb.like(cb.lower(root.get("title")), pattern);
                Predicate summaryMatch = cb.like(cb.lower(cb.coalesce(root.get("summary"), "")), pattern);
                predicates.add(cb.or(titleMatch, summaryMatch));
            }

            if (criteria.startDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startDate"), criteria.startDate()));
            }

            if (criteria.endDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("endDate"), criteria.endDate()));
            }

            if (criteria.city() != null && !criteria.city().isBlank()) {
                String cityPattern = "%" + criteria.city().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.join("venue", JoinType.INNER).get("city")), cityPattern));
            }

            if (criteria.venue() != null && !criteria.venue().isBlank()) {
                String venuePattern = "%" + criteria.venue().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.join("venue", JoinType.INNER).get("name")), venuePattern));
            }

            if (criteria.category() != null && !criteria.category().isBlank()) {
                String cat = criteria.category().trim().toLowerCase();
                var categoryJoin = root.join("category", JoinType.INNER);
                Predicate slugMatch = cb.equal(cb.lower(categoryJoin.get("slug")), cat);
                try {
                    Long categoryId = Long.parseLong(cat);
                    predicates.add(cb.or(slugMatch, cb.equal(categoryJoin.get("id"), categoryId)));
                } catch (NumberFormatException ignored) {
                    predicates.add(slugMatch);
                }
            }

            if (criteria.minPrice() != null || criteria.maxPrice() != null) {
                Join<Event, TicketTier> tierJoin = root.join("ticketTiers", JoinType.INNER);
                if (criteria.minPrice() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(tierJoin.get("unitPrice"), criteria.minPrice()));
                }
                if (criteria.maxPrice() != null) {
                    predicates.add(cb.lessThanOrEqualTo(tierJoin.get("unitPrice"), criteria.maxPrice()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}