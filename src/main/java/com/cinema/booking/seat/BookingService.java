package com.cinema.booking.seat;

import com.cinema.booking.common.ApiException;
import com.cinema.booking.screening.ScreeningDtos.SeatDto;
import com.cinema.booking.user.UserRepository;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seat booking with optimistic locking. No row locks are taken: every request
 * reads the seat, and the version check on UPDATE decides the winner. A loser
 * gets ObjectOptimisticLockingFailureException, which the API maps to 409.
 */
@Service
public class BookingService {
    private final SeatRepository seats;
    private final UserRepository users;

    public BookingService(SeatRepository seats, UserRepository users) {
        this.seats = seats;
        this.users = users;
    }

    @Transactional
    public SeatDto book(long screeningId, int row, int seatNo, long userId) {
        Seat seat = load(screeningId, row, seatNo);
        if (seat.isBooked()) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_BOOKED", "Seat is already booked");
        }
        seat.book(users.getReferenceById(userId), Instant.now());
        seats.saveAndFlush(seat); // UPDATE ... WHERE version = ?  -> 0 rows = lost the race
        return new SeatDto(row, seatNo, true, true);
    }

    @Transactional
    public void release(long screeningId, int row, int seatNo, long userId) {
        Seat seat = load(screeningId, row, seatNo);
        if (!seat.isBookedBy(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_YOUR_SEAT", "You have not booked this seat");
        }
        seat.release();
        seats.saveAndFlush(seat);
    }

    private Seat load(long screeningId, int row, int seatNo) {
        return seats.findByScreeningIdAndRowNoAndSeatNo(screeningId, row, seatNo)
                .orElseThrow(() -> ApiException.notFound("Seat"));
    }
}
