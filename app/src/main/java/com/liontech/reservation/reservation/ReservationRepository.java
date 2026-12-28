package com.liontech.reservation.reservation;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * 같은 자원에서 시간이 1분이라도 겹치는 예약이 있는지 확인한다.
     * 겹침 조건: 기존.시작 < 신규.종료 AND 기존.종료 > 신규.시작
     * (앞 예약의 종료와 뒤 예약의 시작이 정확히 맞닿는 경우는 겹치지 않는다.)
     */
    @Query("""
            select count(r) > 0 from Reservation r
            where r.resource.id = :resourceId
              and r.status in :statuses
              and r.startAt < :endAt
              and r.endAt > :startAt
            """)
    boolean existsOverlap(@Param("resourceId") Long resourceId,
                          @Param("statuses") Collection<ReservationStatus> statuses,
                          @Param("startAt") LocalDateTime startAt,
                          @Param("endAt") LocalDateTime endAt);

    boolean existsByResourceIdAndStatusInAndEndAtAfter(Long resourceId,
                                                       Collection<ReservationStatus> statuses,
                                                       LocalDateTime time);

    @EntityGraph(attributePaths = {"user", "resource"})
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findDetailById(@Param("id") Long id);

    /** 상태 전이(취소·승인·반려 등)가 같은 예약에 동시에 일어나지 않도록 행 잠금을 건다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"user", "resource"})
    @Query("""
            select r from Reservation r
            where r.user.id = :userId
              and (:status is null or r.status = :status)
            order by r.startAt desc, r.id desc
            """)
    Page<Reservation> findMine(@Param("userId") Long userId,
                               @Param("status") ReservationStatus status,
                               Pageable pageable);

    /** 자원의 [from, to) 구간과 겹치는 대기·확정 예약의 시간대를 시작 시각순으로 조회한다. */
    @Query("""
            select r from Reservation r
            where r.resource.id = :resourceId
              and r.status in :statuses
              and r.endAt > :fromAt
              and r.startAt < :toAt
            order by r.startAt asc, r.id asc
            """)
    java.util.List<Reservation> findSchedule(@Param("resourceId") Long resourceId,
                                             @Param("statuses") Collection<ReservationStatus> statuses,
                                             @Param("fromAt") LocalDateTime fromAt,
                                             @Param("toAt") LocalDateTime toAt);

    /** 기간 필터는 [from, to) 구간과 시간이 겹치는 예약을 찾는다. */
    @EntityGraph(attributePaths = {"user", "resource"})
    @Query("""
            select r from Reservation r
            where (:status is null or r.status = :status)
              and (:resourceId is null or r.resource.id = :resourceId)
              and (:fromAt is null or r.endAt > :fromAt)
              and (:toAt is null or r.startAt < :toAt)
            order by r.startAt desc, r.id desc
            """)
    Page<Reservation> search(@Param("status") ReservationStatus status,
                             @Param("resourceId") Long resourceId,
                             @Param("fromAt") LocalDateTime fromAt,
                             @Param("toAt") LocalDateTime toAt,
                             Pageable pageable);
}
