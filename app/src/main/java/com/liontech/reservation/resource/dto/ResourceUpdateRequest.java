package com.liontech.reservation.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResourceUpdateRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @NotBlank @Size(max = 100) String location,
        Integer capacity,
        @Size(max = 300) String amenities,
        @Size(max = 100) String modelName,
        @Size(max = 100) String serialNumber
) {
}
