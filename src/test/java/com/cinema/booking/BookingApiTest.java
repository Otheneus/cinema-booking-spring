package com.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BookingApiTest extends ApiTestBase {

    @Test
    void bookThenSecondUserGets409() {
        long id = createScreening("Up");
        String alice = userToken();
        String bob = userToken();

        Resp first = post("/api/screenings/" + id + "/seats/book", alice, seat(3, 4));
        assertThat(first.status()).isEqualTo(201);

        Resp second = post("/api/screenings/" + id + "/seats/book", bob, seat(3, 4));
        assertThat(second.status()).isEqualTo(409);
        assertThat(second.reason()).isEqualTo("ALREADY_BOOKED");
    }

    @Test
    void seatMapMarksMySeats() {
        long id = createScreening("Big");
        String alice = userToken();
        String bob = userToken();
        post("/api/screenings/" + id + "/seats/book", alice, seat(1, 2));

        var aliceView = get("/api/screenings/" + id + "/seats", alice).body().get("seats").get(1);
        var bobView = get("/api/screenings/" + id + "/seats", bob).body().get("seats").get(1);
        assertThat(aliceView.get("booked").asBoolean()).isTrue();
        assertThat(aliceView.get("mine").asBoolean()).isTrue();
        assertThat(bobView.get("booked").asBoolean()).isTrue();
        assertThat(bobView.get("mine").asBoolean()).isFalse();
    }

    @Test
    void onlyOwnerCanRelease() {
        long id = createScreening("Jaws");
        String alice = userToken();
        String bob = userToken();
        post("/api/screenings/" + id + "/seats/book", alice, seat(2, 2));

        Resp byBob = post("/api/screenings/" + id + "/seats/release", bob, seat(2, 2));
        assertThat(byBob.status()).isEqualTo(403);

        Resp byAlice = post("/api/screenings/" + id + "/seats/release", alice, seat(2, 2));
        assertThat(byAlice.status()).isEqualTo(204);

        // free again -> bob can book it
        assertThat(post("/api/screenings/" + id + "/seats/book", bob, seat(2, 2)).status()).isEqualTo(201);
    }

    @Test
    void seatOutsideRoomIs404AndAnonymousIs401() {
        long id = createScreening("Tron");
        assertThat(post("/api/screenings/" + id + "/seats/book", userToken(), seat(99, 1)).status()).isEqualTo(404);
        assertThat(post("/api/screenings/" + id + "/seats/book", null, seat(1, 1)).status()).isEqualTo(401);
    }
}
