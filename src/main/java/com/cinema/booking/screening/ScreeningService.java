package com.cinema.booking.screening;

import com.cinema.booking.common.ApiException;
import com.cinema.booking.screening.ScreeningDtos.CreateScreeningRequest;
import com.cinema.booking.screening.ScreeningDtos.ScreeningDto;
import com.cinema.booking.screening.ScreeningDtos.SeatDto;
import com.cinema.booking.screening.ScreeningDtos.SeatMapDto;
import com.cinema.booking.seat.Seat;
import com.cinema.booking.seat.SeatRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScreeningService {
    private final ScreeningRepository screenings;
    private final CinemaRepository cinemas;
    private final SeatRepository seats;

    public ScreeningService(ScreeningRepository screenings, CinemaRepository cinemas, SeatRepository seats) {
        this.screenings = screenings;
        this.cinemas = cinemas;
        this.seats = seats;
    }

    @Transactional(readOnly = true)
    public List<ScreeningDto> list() {
        return screenings.findAllByOrderByStartsAtAsc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ScreeningDto get(long id) {
        return toDto(load(id));
    }

    /** Creates the screening plus one seat row per (row, seat) of its cinema. */
    @Transactional
    public ScreeningDto create(CreateScreeningRequest req) {
        Cinema cinema = cinemas.findById(req.cinemaId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "BAD_CINEMA", "Unknown cinema"));
        Screening s = screenings.save(new Screening(req.filmTitle(), req.startsAt(), cinema));
        List<Seat> grid = new ArrayList<>(cinema.getRowsN() * cinema.getSeatsM());
        for (int r = 1; r <= cinema.getRowsN(); r++) {
            for (int c = 1; c <= cinema.getSeatsM(); c++) {
                grid.add(new Seat(s, r, c));
            }
        }
        seats.saveAll(grid);
        return toDto(s);
    }

    /** Seats go with it (ON DELETE CASCADE). */
    @Transactional
    public void delete(long id) {
        screenings.delete(load(id));
    }

    @Transactional(readOnly = true)
    public SeatMapDto seatMap(long id, Long viewerId) {
        Screening s = load(id);
        List<SeatDto> list = seats.findByScreeningIdOrderByRowNoAscSeatNoAsc(id).stream()
                .map(x -> new SeatDto(x.getRowNo(), x.getSeatNo(), x.isBooked(),
                        viewerId != null && x.isBookedBy(viewerId)))
                .toList();
        return new SeatMapDto(s.getId(), s.getFilmTitle(), s.getCinema().getRowsN(), s.getCinema().getSeatsM(), list);
    }

    private Screening load(long id) {
        return screenings.findById(id).orElseThrow(() -> ApiException.notFound("Screening"));
    }

    private ScreeningDto toDto(Screening s) {
        Cinema c = s.getCinema();
        return new ScreeningDto(s.getId(), s.getFilmTitle(), s.getStartsAt(), c.getId(), c.getName(),
                c.getRowsN(), c.getSeatsM(), seats.countByScreeningIdAndBookedByIsNull(s.getId()));
    }
}
