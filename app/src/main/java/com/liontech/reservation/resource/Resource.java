package com.liontech.reservation.resource;

import com.liontech.reservation.common.Times;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "resources")
public class Resource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceStatus status;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 100)
    private String location;

    /** 회의실 전용 */
    private Integer capacity;

    /** 회의실 전용 (구비 비품) */
    @Column(length = 300)
    private String amenities;

    /** 장비 전용 (분류·모델명) */
    @Column(length = 100)
    private String modelName;

    /** 장비 전용 (관리 번호, 중복 불가) */
    @Column(unique = true, length = 100)
    private String serialNumber;

    /** 소프트 삭제(비활성화) 여부 */
    @Column(nullable = false)
    private boolean deleted;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private Resource(String name, ResourceType type, String description, String location) {
        this.name = name;
        this.type = type;
        this.status = ResourceStatus.AVAILABLE;
        this.description = description;
        this.location = location;
    }

    public static Resource room(String name, String description, String location,
                                Integer capacity, String amenities) {
        Resource r = new Resource(name, ResourceType.ROOM, description, location);
        r.capacity = capacity;
        r.amenities = amenities;
        return r;
    }

    public static Resource equipment(String name, String description, String location,
                                     String modelName, String serialNumber) {
        Resource r = new Resource(name, ResourceType.EQUIPMENT, description, location);
        r.modelName = modelName;
        r.serialNumber = serialNumber;
        return r;
    }

    /** 유형별 항목만 반영한다. (유형 자체는 바꿀 수 없다.) */
    public void update(String name, String description, String location,
                       Integer capacity, String amenities, String modelName, String serialNumber) {
        this.name = name;
        this.description = description;
        this.location = location;
        if (type == ResourceType.ROOM) {
            this.capacity = capacity;
            this.amenities = amenities;
        } else {
            this.modelName = modelName;
            this.serialNumber = serialNumber;
        }
    }

    public void changeStatus(ResourceStatus status) {
        this.status = status;
    }

    public void deactivate() {
        this.deleted = true;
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
