package com.cinema.booking.screening;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScreeningRepository extends JpaRepository<Screening, Long> {
    List<Screening> findAllByOrderByStartsAtAsc();
}
