package com.liontech.reservation.reservation;

import com.liontech.reservation.common.ApiException;
import com.liontech.reservation.common.ErrorCode;
import com.liontech.reservation.common.PageResponse;
import com.liontech.reservation.common.Times;
import com.liontech.reservation.reservation.dto.ReservationCreateRequest;
import com.liontech.reservation.reservation.dto.ReservationResponse;
import com.liontech.reservation.reservation.dto.ScheduleSlotResponse;
import com.liontech.reservation.resource.Resource;
import com.liontech.reservation.resource.ResourceRepository;
import com.liontech.reservation.resource.ResourceStatus;
import com.liontech.reservation.resource.ResourceType;
import com.liontech.reservation.security.AuthUser;
import com.liontech.reservation.user.Role;
import com.liontech.reservation.user.UserRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReservationService {

    /** 1회 최대 예약 시간 */
    private static final Duration MAX_DURATION = Duration.ofHours(4);

    /** 일정 조회 최대 기간 */
    private static final Duration MAX_SCHEDULE_RANGE = Duration.ofDays(45);

    private final ReservationRepository reservationRepository;
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;

    // ---------------------------------------------------------------- 일정 조회

    /** 로그인한 직원이 예약 가능한 시간대를 고를 수 있도록 자원의 예약된 시간대만 돌려준다. */
    @Transactional(readOnly = true)
    public java.util.List<ScheduleSlotResponse> schedule(Long resourceId, LocalDateTime from, LocalDateTime to) {
        if (!from.isBefore(to)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "from은 to보다 이전이어야 합니다.");
        }
        if (Duration.between(from, to).compareTo(MAX_SCHEDULE_RANGE) > 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "조회 기간은 최대 45일입니다.");
        }
        resourceRepository.findByIdAndDeletedFalse(resourceId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "존재하지 않는 자원입니다."));
        return reservationRepository.findSchedule(resourceId, ReservationStatus.ACTIVE, from, to).stream()
                .map(ScheduleSlotResponse::from).toList();
    }

    // ---------------------------------------------------------------- 신청

    @Transactional
    public ReservationResponse create(Long userId, ReservationCreateRequest req) {
        validateTime(req.startAt(), req.endAt());

        // 자원 행을 잠가서 같은 자원에 대한 동시 예약 요청을 순서대로 처리한다.
        Resource resource = resourceRepository.findByIdForUpdate(req.resourceId())
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "존재하지 않는 자원입니다."));

        if (resource.getStatus() != ResourceStatus.AVAILABLE) {
            throw new ApiException(ErrorCode.INVALID_STATE,
                    "현재 예약할 수 없는 자원입니다. (상태: " + resource.getStatus() + ")");
        }
        if (reservationRepository.existsOverlap(resource.getId(), ReservationStatus.ACTIVE,
                req.startAt(), req.endAt())) {
            throw new ApiException(ErrorCode.RESERVATION_CONFLICT, "해당 시간에 이미 예약이 있습니다.");
        }

        // 회의실은 즉시 확정, 장비는 관리자 승인 대기
        ReservationStatus status = resource.getType() == ResourceType.ROOM
                ? ReservationStatus.APPROVED : ReservationStatus.PENDING;

        Reservation saved = reservationRepository.save(Reservation.create(
                userRepository.getReferenceById(userId), resource,
                req.startAt(), req.endAt(), req.purpose().trim(), status));
        return ReservationResponse.from(saved);
    }

    // ---------------------------------------------------------------- 조회

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> getMine(Long userId, ReservationStatus status, int page, int size) {
        validatePaging(page, size);
        return PageResponse.of(
                reservationRepository.findMine(userId, status, PageRequest.of(page, size)),
                ReservationResponse::from);
    }

    @Transactional(readOnly = true)
    public ReservationResponse get(Long id, AuthUser caller) {
        Reservation reservation = reservationRepository.findDetailById(id).orElseThrow(ReservationService::notFound);
        if (caller.role() != Role.ADMIN && !reservation.getUser().getId().equals(caller.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "본인의 예약만 조회할 수 있습니다.");
        }
        return ReservationResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> search(ReservationStatus status, Long resourceId,
                                                    LocalDateTime from, LocalDateTime to, int page, int size) {
        validatePaging(page, size);
        if (from != null && to != null && !to.isAfter(from)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "to는 from보다 나중이어야 합니다.");
        }
        return PageResponse.of(
                reservationRepository.search(status, resourceId, from, to, PageRequest.of(page, size)),
                ReservationResponse::from);
    }

    // ---------------------------------------------------------------- 상태 전이

    /** 본인 취소: PENDING·APPROVED, 이용 시작 전까지. */
    @Transactional
    public ReservationResponse cancel(Long id, Long userId) {
        Reservation r = lock(id);
        if (!r.getUser().getId().equals(userId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "본인의 예약만 취소할 수 있습니다.");
        }
        requireActive(r, "취소");
        requireBeforeStart(r, "이용 시작 후에는 취소할 수 없습니다.");
        r.cancel();
        return ReservationResponse.from(r);
    }

    /** 관리자 승인: PENDING → APPROVED, 시작 전. */
    @Transactional
    public ReservationResponse approve(Long id) {
        Reservation r = lock(id);
        if (r.getStatus() != ReservationStatus.PENDING) {
            throw invalidTransition(r, "승인");
        }
        requireBeforeStart(r, "이용 시작 후에는 승인할 수 없습니다.");
        r.approve();
        return ReservationResponse.from(r);
    }

    /** 관리자 반려: PENDING·APPROVED → REJECTED, 시작 전, 사유 필수. */
    @Transactional
    public ReservationResponse reject(Long id, String reason) {
        Reservation r = lock(id);
        requireActive(r, "반려");
        requireBeforeStart(r, "이용 시작 후에는 반려할 수 없습니다.");
        r.reject(reason.trim());
        return ReservationResponse.from(r);
    }

    /** 반납·이용 완료: APPROVED → COMPLETED, 시작 이후. */
    @Transactional
    public ReservationResponse complete(Long id) {
        Reservation r = lock(id);
        requireApprovedAndStarted(r, "이용 완료");
        r.complete();
        return ReservationResponse.from(r);
    }

    /** 노쇼 처리: APPROVED → NO_SHOW, 시작 이후. */
    @Transactional
    public ReservationResponse noShow(Long id) {
        Reservation r = lock(id);
        requireApprovedAndStarted(r, "노쇼 처리");
        r.markNoShow();
        return ReservationResponse.from(r);
    }

    // ---------------------------------------------------------------- 내부

    private Reservation lock(Long id) {
        return reservationRepository.findByIdForUpdate(id).orElseThrow(ReservationService::notFound);
    }

    private void requireActive(Reservation r, String action) {
        if (!ReservationStatus.ACTIVE.contains(r.getStatus())) {
            throw invalidTransition(r, action);
        }
    }

    private void requireApprovedAndStarted(Reservation r, String action) {
        if (r.getStatus() != ReservationStatus.APPROVED) {
            throw invalidTransition(r, action);
        }
        if (Times.now().isBefore(r.getStartAt())) {
            throw new ApiException(ErrorCode.INVALID_STATE, "이용 시작 전에는 " + action + "할 수 없습니다.");
        }
    }

    private void requireBeforeStart(Reservation r, String message) {
        if (!Times.now().isBefore(r.getStartAt())) {
            throw new ApiException(ErrorCode.INVALID_STATE, message);
        }
    }

    private ApiException invalidTransition(Reservation r, String action) {
        return new ApiException(ErrorCode.INVALID_STATE,
                "현재 상태(" + r.getStatus() + ")에서는 " + action + "할 수 없습니다.");
    }

    private void validateTime(LocalDateTime startAt, LocalDateTime endAt) {
        if (startAt.isBefore(Times.now())) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "과거 시각으로는 예약할 수 없습니다.");
        }
        if (!endAt.isAfter(startAt)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "종료 일시는 시작 일시보다 나중이어야 합니다.");
        }
        if (Duration.between(startAt, endAt).compareTo(MAX_DURATION) > 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "1회 최대 예약 시간은 4시간입니다.");
        }
    }

    private void validatePaging(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "page는 0 이상, size는 1~100 사이여야 합니다.");
        }
    }

    private static ApiException notFound() {
        return new ApiException(ErrorCode.NOT_FOUND, "존재하지 않는 예약입니다.");
    }
}
