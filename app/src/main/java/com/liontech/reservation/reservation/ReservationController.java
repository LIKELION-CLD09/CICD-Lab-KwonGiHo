package com.liontech.reservation.reservation;

import com.liontech.reservation.common.PageResponse;
import com.liontech.reservation.reservation.dto.ReservationCreateRequest;
import com.liontech.reservation.reservation.dto.ReservationResponse;
import com.liontech.reservation.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "예약", description = "로그인한 직원의 예약")
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @Operation(summary = "예약 신청 (회의실은 즉시 확정, 장비는 승인 대기 / 시간 중복 시 409)")
    @PostMapping
    public ResponseEntity<ReservationResponse> create(@AuthenticationPrincipal AuthUser user,
                                                      @Valid @RequestBody ReservationCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.create(user.id(), request));
    }

    @Operation(summary = "내 예약 목록 (상태 필터, 페이징, 최근 시작 순)")
    @GetMapping("/me")
    public PageResponse<ReservationResponse> mine(@AuthenticationPrincipal AuthUser user,
                                                  @RequestParam(required = false) ReservationStatus status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return reservationService.getMine(user.id(), status, page, size);
    }

    @Operation(summary = "예약 상세 (본인 또는 관리자, 타인 예약은 403)")
    @GetMapping("/{id}")
    public ReservationResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return reservationService.get(id, user);
    }

    @Operation(summary = "예약 취소 (본인, 이용 시작 전 PENDING·APPROVED만 가능)")
    @PatchMapping("/{id}/cancel")
    public ReservationResponse cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return reservationService.cancel(id, user.id());
    }
}
