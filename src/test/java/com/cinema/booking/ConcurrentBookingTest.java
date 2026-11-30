package com.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinema.booking.auth.TokenService;
import com.cinema.booking.seat.SeatRepository;
import com.cinema.booking.user.AppUser;
import com.cinema.booking.user.Role;
import com.cinema.booking.user.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 100 different users fire POST /book for the same seat at the same instant.
 * Exactly one must get 201; the other 99 must get 409. Done for 5 seats.
 */
class ConcurrentBookingTest extends ApiTestBase {

    static final int PARALLEL = 100;
    static final int SEATS = 5;

    @Autowired UserRepository users;
    @Autowired TokenService tokens;
    @Autowired SeatRepository seatRepo;

    @Test
    void hundredParallelRequestsBookEachSeatExactlyOnce() throws Exception {
        long screeningId = createScreening("Race Condition");

        // 100 users; tokens issued directly (skips 100 bcrypt hashes)
        List<String> userTokens = new ArrayList<>();
        for (int i = 0; i < PARALLEL; i++) {
            AppUser u = users.save(new AppUser("race-" + UUID.randomUUID(), "x", "Racer " + i, "0", Role.USER));
            userTokens.add(tokens.issue(u));
        }

        int totalVersionConflicts = 0;
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int s = 1; s <= SEATS; s++) {
                final int seatNo = s;
                CountDownLatch go = new CountDownLatch(1);
                List<Future<Resp>> futures = new ArrayList<>();
                for (String t : userTokens) {
                    futures.add(pool.submit(() -> {
                        go.await();
                        return post("/api/screenings/" + screeningId + "/seats/book", t, seat(1, seatNo));
                    }));
                }
                go.countDown(); // release all 100 at once

                List<Resp> results = new ArrayList<>();
                for (Future<Resp> f : futures) results.add(f.get());

                Map<Integer, Long> byStatus = results.stream()
                        .collect(Collectors.groupingBy(Resp::status, Collectors.counting()));
                Map<String, Long> byReason = results.stream().filter(r -> r.status() == 409)
                        .collect(Collectors.groupingBy(Resp::reason, Collectors.counting()));
                System.out.printf("seat 1-%d: %s, 409 reasons %s%n", seatNo, byStatus, byReason);
                totalVersionConflicts += byReason.getOrDefault("VERSION_CONFLICT", 0L).intValue();

                assertThat(byStatus.get(201)).as("successful bookings").isEqualTo(1L);
                assertThat(byStatus.get(409)).as("rejected bookings").isEqualTo((long) PARALLEL - 1);
                assertThat(byStatus.keySet()).containsOnly(201, 409);
            }
        }

        // database agrees: exactly SEATS seats taken, each by one user
        long free = seatRepo.countByScreeningIdAndBookedByIsNull(screeningId);
        assertThat(free).isEqualTo(80 - SEATS);
        Map<Long, Long> versions = seatRepo.findByScreeningIdOrderByRowNoAscSeatNoAsc(screeningId).stream()
                .filter(x -> x.isBooked())
                .collect(Collectors.toMap(x -> (long) x.getSeatNo(), x -> x.getVersion(), (a, b) -> a));
        assertThat(versions.values()).allMatch(v -> v == 1L); // written once, never overwritten
        System.out.printf("total: %d seats x %d requests, %d lost on @Version check%n",
                SEATS, PARALLEL, totalVersionConflicts);
    }
}
