package com.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AuthApiTest extends ApiTestBase {

    @Test
    void registerReturnsTokenThatWorks() {
        Resp reg = register();
        assertThat(reg.status()).isEqualTo(201);
        String token = reg.body().get("token").asText();

        Resp me = get("/api/users/me", token);
        assertThat(me.status()).isEqualTo(200);
        assertThat(me.body().get("username").asText()).isEqualTo(reg.body().get("user").get("username").asText());
        assertThat(me.body().get("role").asText()).isEqualTo("USER");
    }

    @Test
    void loginWithWrongPasswordIs401() {
        Resp r = post("/api/auth/login", null, "{\"username\":\"admin\",\"password\":\"nope\"}");
        assertThat(r.status()).isEqualTo(401);
        assertThat(r.reason()).isEqualTo("BAD_CREDENTIALS");
    }

    @Test
    void duplicateUsernameIs409() {
        String name = register().body().get("user").get("username").asText();
        Resp r = post("/api/auth/register", null,
                "{\"username\":\"" + name + "\",\"password\":\"secret123\",\"fullName\":\"X\",\"phone\":\"1\"}");
        assertThat(r.status()).isEqualTo(409);
    }

    @Test
    void invalidRegistrationIs400() {
        Resp r = post("/api/auth/register", null, "{\"username\":\"x\",\"password\":\"1\",\"fullName\":\"\",\"phone\":\"\"}");
        assertThat(r.status()).isEqualTo(400);
    }

    @Test
    void protectedEndpointsNeedToken() {
        assertThat(get("/api/users/me", null).status()).isEqualTo(401);
        assertThat(get("/api/users/me", "garbage.token.value").status()).isEqualTo(401);
    }

    @Test
    void openApiDocsAreServed() {
        Resp r = get("/v3/api-docs", null);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("paths").has("/api/screenings/{id}/seats/book")).isTrue();
    }
}
