package com.cinema.booking.screening;

import com.cinema.booking.screening.ScreeningDtos.CinemaDto;
import com.cinema.booking.screening.ScreeningDtos.CreateScreeningRequest;
import com.cinema.booking.screening.ScreeningDtos.ScreeningDto;
import com.cinema.booking.screening.ScreeningDtos.SeatDto;
import com.cinema.booking.screening.ScreeningDtos.SeatMapDto;
import com.cinema.booking.screening.ScreeningDtos.SeatRequest;
import com.cinema.booking.seat.BookingService;
import com.cinema.booking.user.UserController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Screenings")
public class ScreeningController {
    private final ScreeningService screenings;
    private final BookingService bookings;
    private final CinemaRepository cinemas;

    public ScreeningController(ScreeningService screenings, BookingService bookings, CinemaRepository cinemas) {
        this.screenings = screenings;
        this.bookings = bookings;
        this.cinemas = cinemas;
    }

    @GetMapping("/cinemas")
    public List<CinemaDto> cinemas() {
        return cinemas.findAll().stream().map(CinemaDto::of).toList();
    }

    @GetMapping("/screenings")
    public List<ScreeningDto> list() {
        return screenings.list();
    }

    @GetMapping("/screenings/{id}")
    public ScreeningDto get(@PathVariable long id) {
        return screenings.get(id);
    }

    @PostMapping("/screenings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a screening (admin)")
    @SecurityRequirement(name = "bearer")
    public ScreeningDto create(@Valid @RequestBody CreateScreeningRequest req) {
        return screenings.create(req);
    }

    @DeleteMapping("/screenings/{id}")
    @Operation(summary = "Delete a screening and its bookings (admin)")
    @SecurityRequirement(name = "bearer")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        screenings.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/screenings/{id}/seats")
    @Operation(summary = "Seat map; with a token, your seats are marked mine=true")
    public SeatMapDto seats(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        return screenings.seatMap(id, jwt == null ? null : UserController.userId(jwt));
    }

    @PostMapping("/screenings/{id}/seats/book")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book a seat. 409 if it is taken or another request won the race")
    @SecurityRequirement(name = "bearer")
    public SeatDto book(@PathVariable long id, @Valid @RequestBody SeatRequest req, @AuthenticationPrincipal Jwt jwt) {
        return bookings.book(id, req.row(), req.seat(), UserController.userId(jwt));
    }

    @PostMapping("/screenings/{id}/seats/release")
    @Operation(summary = "Release a seat you booked")
    @SecurityRequirement(name = "bearer")
    public ResponseEntity<Void> release(@PathVariable long id, @Valid @RequestBody SeatRequest req,
                                        @AuthenticationPrincipal Jwt jwt) {
        bookings.release(id, req.row(), req.seat(), UserController.userId(jwt));
        return ResponseEntity.noContent().build();
    }
}
