package com.liontech.reservation.resource.dto;

import com.liontech.reservation.resource.Resource;
import com.liontech.reservation.resource.ResourceStatus;
import com.liontech.reservation.resource.ResourceType;

public record ResourceResponse(
        Long id,
        String name,
        ResourceType type,
        ResourceStatus status,
        String description,
        String location,
        Integer capacity,
        String amenities,
        String modelName,
        String serialNumber
) {

    public static ResourceResponse from(Resource r) {
        return new ResourceResponse(r.getId(), r.getName(), r.getType(), r.getStatus(),
                r.getDescription(), r.getLocation(), r.getCapacity(), r.getAmenities(),
                r.getModelName(), r.getSerialNumber());
    }
}
