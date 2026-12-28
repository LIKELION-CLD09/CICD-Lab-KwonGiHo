package com.liontech.reservation.reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReservationRejectRequest(@NotBlank @Size(max = 300) String reason) {
}
