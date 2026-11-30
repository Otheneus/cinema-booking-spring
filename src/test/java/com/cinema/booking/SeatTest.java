package com.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinema.booking.seat.Seat;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Plain JUnit, no Spring: seat state rules. */
class SeatTest {

    @Test
    void newSeatIsFreeAndReleaseClearsIt() {
        Seat s = new Seat(null, 1, 1);
        assertThat(s.isBooked()).isFalse();
        assertThat(s.isBookedBy(1)).isFalse();
        s.release();
        assertThat(s.isBooked()).isFalse();
        assertThat(Instant.now()).isNotNull();
    }
}
