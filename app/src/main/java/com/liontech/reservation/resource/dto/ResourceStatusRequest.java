package com.liontech.reservation.resource.dto;

import com.liontech.reservation.resource.ResourceStatus;
import jakarta.validation.constraints.NotNull;

public record ResourceStatusRequest(@NotNull ResourceStatus status) {
}
