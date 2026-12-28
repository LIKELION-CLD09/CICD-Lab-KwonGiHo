package com.liontech.reservation.reservation;

import com.liontech.reservation.common.PageResponse;
import com.liontech.reservation.reservation.dto.ReservationRejectRequest;
import com.liontech.reservation.reservation.dto.ReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "예약 관리(관리자)", description = "ADMIN 전용")
@RestController
@RequestMapping("/api/admin/reservations")
@RequiredArgsConstructor
public class AdminReservationController {

    private final ReservationService reservationService;

    @Operation(summary = "전체 예약 목록 (상태, 자원, 기간 [from,to) 필터, 페이징)")
    @GetMapping
    public PageResponse<ReservationResponse> search(
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(required = false) Long resourceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reservationService.search(status, resourceId, from, to, page, size);
    }

    @Operation(summary = "승인 (PENDING → APPROVED, 이용 시작 전)")
    @PatchMapping("/{id}/approve")
    public ReservationResponse approve(@PathVariable Long id) {
        return reservationService.approve(id);
    }

    @Operation(summary = "반려 (PENDING·APPROVED → REJECTED, 이용 시작 전, 사유 필수)")
    @PatchMapping("/{id}/reject")
    public ReservationResponse reject(@PathVariable Long id, @Valid @RequestBody ReservationRejectRequest request) {
        return reservationService.reject(id, request.reason());
    }

    @Operation(summary = "반납·이용 완료 (APPROVED → COMPLETED, 이용 시작 이후)")
    @PatchMapping("/{id}/complete")
    public ReservationResponse complete(@PathVariable Long id) {
        return reservationService.complete(id);
    }

    @Operation(summary = "노쇼 처리 (APPROVED → NO_SHOW, 이용 시작 이후)")
    @PatchMapping("/{id}/no-show")
    public ReservationResponse noShow(@PathVariable Long id) {
        return reservationService.noShow(id);
    }
}
