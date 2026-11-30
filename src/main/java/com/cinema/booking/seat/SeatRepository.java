package com.cinema.booking.seat;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByScreeningIdOrderByRowNoAscSeatNoAsc(Long screeningId);

    Optional<Seat> findByScreeningIdAndRowNoAndSeatNo(Long screeningId, int rowNo, int seatNo);

    long countByScreeningIdAndBookedByIsNull(Long screeningId);

    long countByScreeningId(Long screeningId);
}
