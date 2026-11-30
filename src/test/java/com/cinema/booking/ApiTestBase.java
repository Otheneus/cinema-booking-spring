package com.cinema.booking;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Boots the whole app on a random port against Testcontainers PostgreSQL and talks to it over real HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
public abstract class ApiTestBase {

    protected static final JsonMapper JSON = JsonMapper.builder().build();
    protected static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${local.server.port}")
    protected int port;

    protected record Resp(int status, JsonNode body) {
        public String reason() {
            return body != null && body.has("reason") ? body.get("reason").asText() : null;
        }
    }

    protected Resp call(String method, String path, String token, String json) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .timeout(Duration.ofSeconds(60))
                    .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(json));
            if (json != null) b.header("Content-Type", "application/json");
            if (token != null) b.header("Authorization", "Bearer " + token);
            HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode body = r.body() == null || r.body().isBlank() ? null : JSON.readTree(r.body());
            return new Resp(r.statusCode(), body);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    protected Resp get(String path, String token) { return call("GET", path, token, null); }
    protected Resp post(String path, String token, String json) { return call("POST", path, token, json); }

    protected String adminToken() {
        Resp r = post("/api/auth/login", null, "{\"username\":\"admin\",\"password\":\"admin123\"}");
        return r.body().get("token").asText();
    }

    /** Registers a fresh user and returns the login response (token + user). */
    protected Resp register() {
        String name = "u" + UUID.randomUUID().toString().substring(0, 8);
        return post("/api/auth/register", null,
                "{\"username\":\"" + name + "\",\"password\":\"secret123\",\"fullName\":\"Test User\",\"phone\":\"123\"}");
    }

    protected String userToken() {
        return register().body().get("token").asText();
    }

    /** Admin creates a screening in cinema 2 (8 x 10). Returns its id. */
    protected long createScreening(String title) {
        Resp r = post("/api/screenings", adminToken(),
                "{\"filmTitle\":\"" + title + "\",\"startsAt\":\"2030-01-01T20:00:00\",\"cinemaId\":2}");
        if (r.status() != 201) throw new IllegalStateException("create screening: " + r);
        return r.body().get("id").asLong();
    }

    protected static String seat(int row, int seat) {
        return "{\"row\":" + row + ",\"seat\":" + seat + "}";
    }
}
