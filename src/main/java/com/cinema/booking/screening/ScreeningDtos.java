package com.cinema.booking.screening;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class ScreeningDtos {
    private ScreeningDtos() {}

    public record CinemaDto(Long id, String name, int rowsN, int seatsM) {
        public static CinemaDto of(Cinema c) {
            return new CinemaDto(c.getId(), c.getName(), c.getRowsN(), c.getSeatsM());
        }
    }

    public record ScreeningDto(Long id, String filmTitle, LocalDateTime startsAt, Long cinemaId,
                               String cinemaName, int rowsN, int seatsM, long freeSeats) {}

    public record CreateScreeningRequest(
            @NotBlank @Size(max = 200) String filmTitle,
            @NotNull LocalDateTime startsAt,
            @NotNull Long cinemaId) {}

    public record SeatDto(int row, int seat, boolean booked, boolean mine) {}

    public record SeatMapDto(Long screeningId, String filmTitle, int rowsN, int seatsM, List<SeatDto> seats) {}

    public record SeatRequest(@Min(1) int row, @Min(1) int seat) {}
}
