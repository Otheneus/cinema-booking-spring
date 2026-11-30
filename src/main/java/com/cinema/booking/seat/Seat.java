package com.cinema.booking.seat;

import com.cinema.booking.screening.Screening;
import com.cinema.booking.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * One physical seat of one screening. Booking writes {@code bookedBy}; the
 * {@code @Version} column makes Hibernate run
 * {@code UPDATE seat ... WHERE id = ? AND version = ?}, so of N requests that
 * read the same free seat only the first UPDATE matches a row.
 */
@Entity
@Table(name = "seat")
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "screening_id")
    private Screening screening;

    @Column(name = "row_no", nullable = false)
    private int rowNo;

    @Column(name = "seat_no", nullable = false)
    private int seatNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booked_by")
    private AppUser bookedBy;

    @Column(name = "booked_at")
    private Instant bookedAt;

    @Version
    private long version;

    protected Seat() {}

    public Seat(Screening screening, int rowNo, int seatNo) {
        this.screening = screening;
        this.rowNo = rowNo;
        this.seatNo = seatNo;
    }

    public boolean isBooked() { return bookedBy != null; }

    public boolean isBookedBy(long userId) {
        return bookedBy != null && bookedBy.getId() == userId;
    }

    public void book(AppUser user, Instant at) {
        this.bookedBy = user;
        this.bookedAt = at;
    }

    public void release() {
        this.bookedBy = null;
        this.bookedAt = null;
    }

    public Long getId() { return id; }
    public int getRowNo() { return rowNo; }
    public int getSeatNo() { return seatNo; }
    public long getVersion() { return version; }
}
