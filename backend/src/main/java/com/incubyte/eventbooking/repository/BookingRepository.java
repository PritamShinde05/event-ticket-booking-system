package com.incubyte.eventbooking.repository;

import com.incubyte.eventbooking.entity.Booking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("SELECT b FROM Booking b JOIN FETCH b.event JOIN FETCH b.user WHERE b.user.id = :userId ORDER BY b.bookedAt DESC")
    List<Booking> findByUserIdWithEventAndUser(@Param("userId") Long userId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.event JOIN FETCH b.user WHERE b.id = :id")
    Optional<Booking> findByIdWithEventAndUser(@Param("id") Long id);

    boolean existsByEventId(Long eventId);
}