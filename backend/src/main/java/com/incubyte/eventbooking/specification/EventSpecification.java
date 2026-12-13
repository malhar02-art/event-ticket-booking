package com.incubyte.eventbooking.specification;

import com.incubyte.eventbooking.dto.request.EventSearch;
import com.incubyte.eventbooking.entity.Event;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;

public final class EventSpecification {
    private EventSpecification() {
    }

    public static Specification<Event> upcoming(EventSearch filter) {
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start date must not exceed end date");
        }
        var min = filter.minPrice();
        var max = filter.maxPrice();
        if ((min != null && min.signum() < 0) || (max != null && max.signum() < 0)
                || (min != null && max != null && min.compareTo(max) > 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid price range");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        return (root, query, cb) -> {
            var conditions = new ArrayList<Predicate>();
            var start = root.<LocalDateTime>get("startsAt");
            conditions.add(cb.greaterThan(start, now));
            if (hasText(filter.name())) {
                conditions.add(cb.gt(cb.locate(root.get("name"), filter.name().strip()), 0));
            }
            if (hasText(filter.venue())) {
                conditions.add(cb.gt(cb.locate(root.get("venue"), filter.venue().strip()), 0));
            }
            if (hasText(filter.category())) {
                conditions.add(cb.equal(root.get("category"), filter.category().strip()));
            }
            if (filter.from() != null) {
                conditions.add(cb.greaterThanOrEqualTo(start, filter.from().atStartOfDay()));
            }
            if (filter.to() != null) {
                conditions.add(cb.lessThan(start, filter.to().plusDays(1).atStartOfDay()));
            }
            if (min != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("ticketPrice"), min));
            }
            if (max != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("ticketPrice"), max));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
