package com.liontech.reservation.reservation;

import com.liontech.reservation.common.Times;
import com.liontech.reservation.resource.Resource;
import com.liontech.reservation.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "reservations",
        indexes = @Index(name = "idx_reservation_resource_time", columnList = "resource_id, start_at, end_at"))
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id", nullable = false)
    private Resource resource;

    @Column(nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private LocalDateTime endAt;

    @Column(nullable = false, length = 200)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(length = 300)
    private String rejectReason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private Reservation(User user, Resource resource, LocalDateTime startAt, LocalDateTime endAt,
                        String purpose, ReservationStatus status) {
        this.user = user;
        this.resource = resource;
        this.startAt = startAt;
        this.endAt = endAt;
        this.purpose = purpose;
        this.status = status;
    }

    public static Reservation create(User user, Resource resource, LocalDateTime startAt,
                                     LocalDateTime endAt, String purpose, ReservationStatus status) {
        return new Reservation(user, resource, startAt, endAt, purpose, status);
    }

    public void approve() {
        this.status = ReservationStatus.APPROVED;
    }

    public void reject(String reason) {
        this.status = ReservationStatus.REJECTED;
        this.rejectReason = reason;
    }

    public void cancel() {
        this.status = ReservationStatus.CANCELED;
    }

    public void complete() {
        this.status = ReservationStatus.COMPLETED;
    }

    public void markNoShow() {
        this.status = ReservationStatus.NO_SHOW;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = Times.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Times.now();
    }
}
