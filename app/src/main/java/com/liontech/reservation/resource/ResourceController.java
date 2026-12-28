package com.liontech.reservation.resource;

import com.liontech.reservation.common.PageResponse;
import com.liontech.reservation.resource.dto.ResourceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.liontech.reservation.reservation.ReservationService;
import com.liontech.reservation.reservation.dto.ScheduleSlotResponse;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "자원 조회", description = "로그인한 직원이 회의실·장비를 조회")
@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService resourceService;
    private final ReservationService reservationService;

    @Operation(summary = "자원 목록·검색 (유형, 상태, 최소 수용 인원, 이름·위치 키워드, 페이징)")
    @GetMapping
    public PageResponse<ResourceResponse> search(
            @RequestParam(required = false) ResourceType type,
            @RequestParam(required = false) ResourceStatus status,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return resourceService.search(type, status, minCapacity, keyword, page, size);
    }

    @Operation(summary = "자원 상세 조회")
    @GetMapping("/{id}")
    public ResourceResponse get(@PathVariable Long id) {
        return resourceService.get(id);
    }

    @Operation(summary = "자원의 예약된 시간대 조회 ([from, to) 구간, 최대 45일, 예약자 정보 없음)")
    @GetMapping("/{id}/schedule")
    public List<ScheduleSlotResponse> schedule(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return reservationService.schedule(id, from, to);
    }
}
