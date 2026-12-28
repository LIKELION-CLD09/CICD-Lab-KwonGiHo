package com.liontech.reservation.resource.dto;

import com.liontech.reservation.resource.ResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResourceCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull ResourceType type,
        @Size(max = 500) String description,
        @NotBlank @Size(max = 100) String location,
        Integer capacity,
        @Size(max = 300) String amenities,
        @Size(max = 100) String modelName,
        @Size(max = 100) String serialNumber
) {
}
