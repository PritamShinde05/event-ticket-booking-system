package com.incubyte.eventbooking.repository;

import com.incubyte.eventbooking.entity.Event;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {

    boolean existsByEventCodeIgnoreCase(String eventCode);

    boolean existsByEventCodeIgnoreCaseAndIdNot(String eventCode, Long id);

    List<Event> findByEventDateTimeAfterOrderByEventDateTimeAsc(Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT e FROM Event e
            WHERE (:name IS NULL OR LOWER(e.name) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:venue IS NULL OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :venue, '%')))
              AND (:category IS NULL OR LOWER(e.category) = LOWER(:category))
              AND (:startDate IS NULL OR e.eventDateTime >= :startDate)
              AND (:endDate IS NULL OR e.eventDateTime <= :endDate)
              AND (:minPrice IS NULL OR e.ticketPrice >= :minPrice)
              AND (:maxPrice IS NULL OR e.ticketPrice <= :maxPrice)
            ORDER BY e.eventDateTime ASC
            """)
    List<Event> searchEvents(
            @Param("name") String name,
            @Param("venue") String venue,
            @Param("category") String category,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice
    );
}