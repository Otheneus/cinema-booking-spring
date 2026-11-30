package com.cinema.booking.screening;

import jakarta.persistence.*;

/** Fixed auditorium: a rectangle of rowsN x seatsM seats (seeded by Flyway). */
@Entity
@Table(name = "cinema")
public class Cinema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "rows_n", nullable = false)
    private int rowsN;

    @Column(name = "seats_m", nullable = false)
    private int seatsM;

    protected Cinema() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getRowsN() { return rowsN; }
    public int getSeatsM() { return seatsM; }
}
