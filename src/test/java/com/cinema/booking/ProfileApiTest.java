package com.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProfileApiTest extends ApiTestBase {

    @Test
    void staleVersionIsRejected() {
        String token = userToken();
        long v0 = get("/api/users/me", token).body().get("version").asLong();

        Resp ok = call("PUT", "/api/users/me", token,
                "{\"fullName\":\"New Name\",\"phone\":\"555\",\"version\":" + v0 + "}");
        assertThat(ok.status()).isEqualTo(200);
        assertThat(ok.body().get("version").asLong()).isEqualTo(v0 + 1);

        // a second tab still holding v0
        Resp stale = call("PUT", "/api/users/me", token,
                "{\"fullName\":\"Other\",\"phone\":\"666\",\"version\":" + v0 + "}");
        assertThat(stale.status()).isEqualTo(409);
        assertThat(stale.reason()).isEqualTo("VERSION_CONFLICT");
        assertThat(get("/api/users/me", token).body().get("fullName").asText()).isEqualTo("New Name");
    }

    @Test
    void deletingUserFreesTheirSeats() {
        long id = createScreening("Rocky");
        String token = userToken();
        post("/api/screenings/" + id + "/seats/book", token, seat(5, 5));
        long v = get("/api/users/me", token).body().get("version").asLong();

        assertThat(call("DELETE", "/api/users/me?version=" + (v + 7), token, null).status()).isEqualTo(409);
        assertThat(call("DELETE", "/api/users/me?version=" + v, token, null).status()).isEqualTo(204);

        assertThat(get("/api/screenings/" + id, null).body().get("freeSeats").asLong()).isEqualTo(80);
    }
}
