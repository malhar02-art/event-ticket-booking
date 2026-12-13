package com.incubyte.eventbooking.repository;

import com.incubyte.eventbooking.entity.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @EntityGraph(attributePaths = "event")
    List<Booking> findByUserIdOrderByBookedAtDescIdDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Booking> findForUpdateByIdAndUserId(Long id, Long userId);

    boolean existsByEventId(Long eventId);
}
