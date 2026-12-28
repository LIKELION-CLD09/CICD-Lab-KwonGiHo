package com.liontech.reservation.reservation.dto;

import com.liontech.reservation.reservation.Reservation;
import com.liontech.reservation.reservation.ReservationStatus;
import java.time.LocalDateTime;

/** 자원의 예약된 시간대. 개인정보(예약자, 목적)는 포함하지 않는다. */
public record ScheduleSlotResponse(LocalDateTime startAt, LocalDateTime endAt, ReservationStatus status) {

    public static ScheduleSlotResponse from(Reservation r) {
        return new ScheduleSlotResponse(r.getStartAt(), r.getEndAt(), r.getStatus());
    }
}
