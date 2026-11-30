package com.cinema.booking.screening;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "screening")
public class Screening {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "film_title", nullable = false)
    private String filmTitle;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cinema_id")
    private Cinema cinema;

    protected Screening() {}

    public Screening(String filmTitle, LocalDateTime startsAt, Cinema cinema) {
        this.filmTitle = filmTitle;
        this.startsAt = startsAt;
        this.cinema = cinema;
    }

    public Long getId() { return id; }
    public String getFilmTitle() { return filmTitle; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public Cinema getCinema() { return cinema; }
}
