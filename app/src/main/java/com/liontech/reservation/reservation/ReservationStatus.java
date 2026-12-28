package com.liontech.reservation.reservation;

import java.util.List;

public enum ReservationStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELED,
    COMPLETED,
    NO_SHOW;

    /** 시간 겹침 비교와 자원 상태 변경 제한의 대상이 되는 상태(대기·확정). */
    public static final List<ReservationStatus> ACTIVE = List.of(PENDING, APPROVED);
}
