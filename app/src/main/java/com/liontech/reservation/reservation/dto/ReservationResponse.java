package com.liontech.reservation.reservation.dto;

import com.liontech.reservation.reservation.Reservation;
import com.liontech.reservation.reservation.ReservationStatus;
import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long resourceId,
        String resourceName,
        Long userId,
        String userName,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String purpose,
        ReservationStatus status,
        String rejectReason
) {

    public static ReservationResponse from(Reservation r) {
        return new ReservationResponse(r.getId(), r.getResource().getId(), r.getResource().getName(),
                r.getUser().getId(), r.getUser().getName(), r.getStartAt(), r.getEndAt(), r.getPurpose(),
                r.getStatus(), r.getRejectReason());
    }
}
