package com.liontech.reservation.resource;

import com.liontech.reservation.common.ApiException;
import com.liontech.reservation.common.ErrorCode;
import com.liontech.reservation.common.PageResponse;
import com.liontech.reservation.common.Times;
import com.liontech.reservation.reservation.ReservationRepository;
import com.liontech.reservation.reservation.ReservationStatus;
import com.liontech.reservation.resource.dto.ResourceCreateRequest;
import com.liontech.reservation.resource.dto.ResourceResponse;
import com.liontech.reservation.resource.dto.ResourceUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final ReservationRepository reservationRepository;

    @Transactional
    public ResourceResponse create(ResourceCreateRequest req) {
        String serial = blankToNull(req.serialNumber());
        Resource resource;
        if (req.type() == ResourceType.ROOM) {
            requireCapacity(req.capacity());
            resource = Resource.room(req.name().trim(), req.description(), req.location().trim(),
                    req.capacity(), req.amenities());
        } else {
            requireEquipmentFields(req.modelName(), serial);
            if (resourceRepository.existsBySerialNumber(serial)) {
                throw duplicateSerial();
            }
            resource = Resource.equipment(req.name().trim(), req.description(), req.location().trim(),
                    req.modelName().trim(), serial);
        }
        try {
            return ResourceResponse.from(resourceRepository.saveAndFlush(resource));
        } catch (DataIntegrityViolationException e) {
            throw duplicateSerial();
        }
    }

    @Transactional
    public ResourceResponse update(Long id, ResourceUpdateRequest req) {
        Resource resource = getForUpdate(id);
        String serial = blankToNull(req.serialNumber());
        if (resource.getType() == ResourceType.ROOM) {
            requireCapacity(req.capacity());
        } else {
            requireEquipmentFields(req.modelName(), serial);
            if (!serial.equals(resource.getSerialNumber()) && resourceRepository.existsBySerialNumber(serial)) {
                throw duplicateSerial();
            }
        }
        resource.update(req.name().trim(), req.description(), req.location().trim(),
                req.capacity(), req.amenities(),
                req.modelName() == null ? null : req.modelName().trim(), serial);
        try {
            resourceRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw duplicateSerial();
        }
        return ResourceResponse.from(resource);
    }

    @Transactional
    public ResourceResponse changeStatus(Long id, ResourceStatus status) {
        Resource resource = getForUpdate(id);
        if (status != ResourceStatus.AVAILABLE) {
            rejectIfActiveReservation(resource);
        }
        resource.changeStatus(status);
        return ResourceResponse.from(resource);
    }

    @Transactional
    public void deactivate(Long id) {
        Resource resource = getForUpdate(id);
        rejectIfActiveReservation(resource);
        resource.deactivate();
    }

    @Transactional(readOnly = true)
    public ResourceResponse get(Long id) {
        return ResourceResponse.from(resourceRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(ResourceService::notFound));
    }

    @Transactional(readOnly = true)
    public PageResponse<ResourceResponse> search(ResourceType type, ResourceStatus status,
                                                 Integer minCapacity, String keyword, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "page는 0 이상, size는 1~100 사이여야 합니다.");
        }
        if (minCapacity != null && minCapacity < 1) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "minCapacity는 1 이상이어야 합니다.");
        }
        return PageResponse.of(
                resourceRepository.search(type, status, minCapacity, blankToNull(keyword),
                        PageRequest.of(page, size, Sort.by("id"))),
                ResourceResponse::from);
    }

    private Resource getForUpdate(Long id) {
        return resourceRepository.findByIdForUpdate(id)
                .filter(r -> !r.isDeleted())
                .orElseThrow(ResourceService::notFound);
    }

    /** 아직 끝나지 않은 대기·확정 예약이 있으면 자원 상태를 바꾸거나 비활성화할 수 없다. */
    private void rejectIfActiveReservation(Resource resource) {
        if (reservationRepository.existsByResourceIdAndStatusInAndEndAtAfter(
                resource.getId(), ReservationStatus.ACTIVE, Times.now())) {
            throw new ApiException(ErrorCode.INVALID_STATE,
                    "종료되지 않은 대기·확정 예약이 있어 변경할 수 없습니다. 예약을 먼저 반려하거나 처리해 주세요.");
        }
    }

    private static void requireCapacity(Integer capacity) {
        if (capacity == null || capacity < 1) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "회의실은 수용 인원(1 이상)이 필요합니다.");
        }
    }

    private static void requireEquipmentFields(String modelName, String serial) {
        if (modelName == null || modelName.isBlank() || serial == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "장비는 분류·모델명과 관리 번호가 필요합니다.");
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static ApiException notFound() {
        return new ApiException(ErrorCode.NOT_FOUND, "존재하지 않는 자원입니다.");
    }

    private static ApiException duplicateSerial() {
        return new ApiException(ErrorCode.DUPLICATE_VALUE, "이미 사용 중인 관리 번호입니다.");
    }
}
