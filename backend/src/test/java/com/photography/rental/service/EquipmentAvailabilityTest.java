package com.photography.rental.service;

import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.EquipmentDailyAvailability;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.Schedule;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EquipmentAvailabilityTest {

    private final EquipmentService service = new EquipmentService(null, null, Clock.systemUTC());

    @Test
    void dailyAvailabilityMapsThreeStatusesFromPeakOccupation() {
        Equipment equipment = equipment(3);
        List<Schedule> periods = List.of(
                // 2030-01-02 占用 1 台 -> PARTIAL
                period("2030-01-02T09:00:00", "2030-01-02T12:00:00", 1),
                // 2030-01-03 两个重叠档期合计峰值 3 台 -> UNAVAILABLE
                period("2030-01-03T09:00:00", "2030-01-03T12:00:00", 2),
                period("2030-01-03T10:00:00", "2030-01-03T15:00:00", 1)
        );

        List<EquipmentDailyAvailability> days = service.buildDailyAvailability(
                equipment, LocalDate.parse("2030-01-01"), LocalDate.parse("2030-01-03"), periods);

        assertThat(days).hasSize(3);
        assertThat(days.get(0)).satisfies(day -> {
            assertThat(day.getDate()).isEqualTo("2030-01-01");
            assertThat(day.getCapacity()).isEqualTo(3);
            assertThat(day.getAvailable()).isEqualTo(3);
            assertThat(day.getStatus()).isEqualTo("AVAILABLE");
        });
        assertThat(days.get(1)).satisfies(day -> {
            assertThat(day.getDate()).isEqualTo("2030-01-02");
            assertThat(day.getAvailable()).isEqualTo(2);
            assertThat(day.getStatus()).isEqualTo("PARTIAL");
        });
        assertThat(days.get(2)).satisfies(day -> {
            assertThat(day.getDate()).isEqualTo("2030-01-03");
            assertThat(day.getAvailable()).isZero();
            assertThat(day.getStatus()).isEqualTo("UNAVAILABLE");
        });
    }

    @Test
    void dayBoundaryUsesHalfOpenInterval() {
        Equipment equipment = equipment(2);
        List<Schedule> periods = List.of(
                // 结束时间正好是次日 00:00，不应占用次日
                period("2030-02-01T20:00:00", "2030-02-02T00:00:00", 2),
                // 跨日档期：2 日 22:00 ~ 3 日 02:00，两天都占用
                period("2030-02-02T22:00:00", "2030-02-03T02:00:00", 1)
        );

        List<EquipmentDailyAvailability> days = service.buildDailyAvailability(
                equipment, LocalDate.parse("2030-02-01"), LocalDate.parse("2030-02-03"), periods);

        assertThat(days).extracting(EquipmentDailyAvailability::getDate)
                .containsExactly("2030-02-01", "2030-02-02", "2030-02-03");
        assertThat(days).extracting(EquipmentDailyAvailability::getStatus)
                .containsExactly("UNAVAILABLE", "PARTIAL", "PARTIAL");
        assertThat(days).extracting(EquipmentDailyAvailability::getAvailable)
                .containsExactly(0, 1, 1);
    }

    @Test
    void invalidDateRangeIsRejectedBeforeQueryingEquipment() {
        assertThatThrownBy(() -> service.getDailyAvailability(
                1L, LocalDate.parse("2030-01-10"), LocalDate.parse("2030-01-09")))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).getCode()).isEqualTo(400));

        assertThatThrownBy(() -> service.getDailyAvailability(
                1L, LocalDate.parse("2030-01-01"), LocalDate.parse("2030-03-05")))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).getCode()).isEqualTo(400));

        assertThatThrownBy(() -> service.getDailyAvailability(1L, null, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).getCode()).isEqualTo(400));
    }

    @Test
    void sixtyTwoDayInclusiveSpanIsAccepted() {
        Equipment equipment = equipment(1);
        List<EquipmentDailyAvailability> days = service.buildDailyAvailability(
                equipment, LocalDate.parse("2030-01-01"), LocalDate.parse("2030-03-03"), List.of());
        assertThat(days).hasSize(62);
        assertThat(days.get(days.size() - 1).getDate()).isEqualTo("2030-03-03");
    }

    private Equipment equipment(int capacity) {
        Equipment equipment = new Equipment();
        equipment.setId(1L);
        equipment.setStatus("ON_SALE");
        equipment.setStock(capacity);
        equipment.setAvailableStock(capacity);
        return equipment;
    }

    private Schedule period(String start, String end, int quantity) {
        Schedule schedule = new Schedule();
        schedule.setStartTime(LocalDateTime.parse(start));
        schedule.setEndTime(LocalDateTime.parse(end));
        schedule.setQuantity(quantity);
        return schedule;
    }
}
