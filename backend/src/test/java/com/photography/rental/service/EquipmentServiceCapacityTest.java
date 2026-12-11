package com.photography.rental.service;

import com.photography.rental.entity.Schedule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EquipmentServiceCapacityTest {

    private final EquipmentService service = new EquipmentService(null, null, Clock.systemUTC());

    @Test
    void peakUsesOverlappingQuantityNotAllTimeTotal() {
        List<Schedule> periods = List.of(
                period("2030-01-01T09:00:00", "2030-01-01T12:00:00", 1),
                period("2030-01-01T11:00:00", "2030-01-01T15:00:00", 2),
                period("2030-01-02T09:00:00", "2030-01-02T12:00:00", 3)
        );

        assertThat(service.peakOccupiedQuantity(periods)).isEqualTo(3);
    }

    @Test
    void adjacentPeriodsDoNotOverlap() {
        List<Schedule> periods = List.of(
                period("2030-01-01T09:00:00", "2030-01-01T12:00:00", 2),
                period("2030-01-01T12:00:00", "2030-01-01T15:00:00", 2)
        );

        assertThat(service.peakOccupiedQuantity(periods)).isEqualTo(2);
    }

    @Test
    void noPeriodsMeansZeroOccupiedPeak() {
        assertThat(service.peakOccupiedQuantity(List.of())).isZero();
    }

    @Test
    void queryWindowCountsOnlyOccupationInsideAvailabilityPeriod() {
        List<Schedule> periods = List.of(
                period("2030-01-01T09:00:00", "2030-01-01T12:00:00", 2),
                period("2030-01-03T09:00:00", "2030-01-03T15:00:00", 3)
        );

        assertThat(service.peakOccupiedQuantity(
                periods,
                LocalDateTime.parse("2030-01-01T10:00:00"),
                LocalDateTime.parse("2030-01-01T11:00:00")
        )).isEqualTo(2);
    }

    private Schedule period(String start, String end, int quantity) {
        Schedule schedule = new Schedule();
        schedule.setStartTime(LocalDateTime.parse(start));
        schedule.setEndTime(LocalDateTime.parse(end));
        schedule.setQuantity(quantity);
        return schedule;
    }
}
