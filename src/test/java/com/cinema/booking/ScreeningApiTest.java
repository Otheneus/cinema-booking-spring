package com.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinema.booking.seat.SeatRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ScreeningApiTest extends ApiTestBase {

    @Autowired
    SeatRepository seats;

    @Test
    void cinemasAreSeeded() {
        Resp r = get("/api/cinemas", null);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().size()).isEqualTo(2);
    }

    @Test
    void adminCreatesScreeningWithFullSeatGrid() {
        long id = createScreening("Dune");
        assertThat(seats.countByScreeningId(id)).isEqualTo(80); // cinema 2 = 8 x 10

        Resp map = get("/api/screenings/" + id + "/seats", null);
        assertThat(map.status()).isEqualTo(200);
        assertThat(map.body().get("rowsN").asInt()).isEqualTo(8);
        assertThat(map.body().get("seats").size()).isEqualTo(80);
        assertThat(get("/api/screenings/" + id, null).body().get("freeSeats").asLong()).isEqualTo(80);
    }

    @Test
    void normalUserCannotCreateOrDelete() {
        String token = userToken();
        Resp create = post("/api/screenings", token,
                "{\"filmTitle\":\"X\",\"startsAt\":\"2030-01-01T20:00:00\",\"cinemaId\":1}");
        assertThat(create.status()).isEqualTo(403);

        long id = createScreening("Alien");
        assertThat(call("DELETE", "/api/screenings/" + id, token, null).status()).isEqualTo(403);
        assertThat(call("DELETE", "/api/screenings/" + id, null, null).status()).isEqualTo(401);
    }

    @Test
    void unknownCinemaIs400() {
        Resp r = post("/api/screenings", adminToken(),
                "{\"filmTitle\":\"X\",\"startsAt\":\"2030-01-01T20:00:00\",\"cinemaId\":999}");
        assertThat(r.status()).isEqualTo(400);
    }

    @Test
    void deletingScreeningRemovesItsSeatsAndBookings() {
        long id = createScreening("Heat");
        assertThat(post("/api/screenings/" + id + "/seats/book", userToken(), seat(1, 1)).status()).isEqualTo(201);

        assertThat(call("DELETE", "/api/screenings/" + id, adminToken(), null).status()).isEqualTo(204);
        assertThat(seats.countByScreeningId(id)).isZero();
        assertThat(get("/api/screenings/" + id, null).status()).isEqualTo(404);
    }
}
