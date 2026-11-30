CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    phone         VARCHAR(30)  NOT NULL,
    role          VARCHAR(10)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0
);

CREATE TABLE cinema (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    rows_n  INT NOT NULL CHECK (rows_n > 0),
    seats_m INT NOT NULL CHECK (seats_m > 0)
);

CREATE TABLE screening (
    id         BIGSERIAL PRIMARY KEY,
    film_title VARCHAR(200) NOT NULL,
    starts_at  TIMESTAMP    NOT NULL,
    cinema_id  BIGINT       NOT NULL REFERENCES cinema (id)
);

-- One row per physical seat of a screening. Booking = set booked_by
-- under a @Version check (optimistic locking).
CREATE TABLE seat (
    id           BIGSERIAL PRIMARY KEY,
    screening_id BIGINT NOT NULL REFERENCES screening (id) ON DELETE CASCADE,
    row_no       INT    NOT NULL,
    seat_no      INT    NOT NULL,
    booked_by    BIGINT REFERENCES app_user (id) ON DELETE SET NULL,
    booked_at    TIMESTAMP WITH TIME ZONE,
    version      BIGINT NOT NULL DEFAULT 0,
    UNIQUE (screening_id, row_no, seat_no)
);

CREATE INDEX seat_booked_by_idx ON seat (booked_by);

INSERT INTO cinema (name, rows_n, seats_m) VALUES
    ('IMAX Room 1', 10, 15),
    ('Standard Room 2', 8, 10);
