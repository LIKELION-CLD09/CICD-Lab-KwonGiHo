package com.liontech.reservation.resource;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResourceRepository extends JpaRepository<Resource, Long> {

    boolean existsBySerialNumber(String serialNumber);

    Optional<Resource> findByIdAndDeletedFalse(Long id);

    /** 예약·상태 변경이 같은 자원을 동시에 건드리지 못하도록 행 잠금을 건다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Resource r where r.id = :id")
    Optional<Resource> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select r from Resource r
            where r.deleted = false
              and (:type is null or r.type = :type)
              and (:status is null or r.status = :status)
              and (:minCapacity is null or r.capacity >= :minCapacity)
              and (:keyword is null
                   or lower(r.name) like lower(concat('%', :keyword, '%'))
                   or lower(r.location) like lower(concat('%', :keyword, '%')))
            """)
    Page<Resource> search(@Param("type") ResourceType type,
                          @Param("status") ResourceStatus status,
                          @Param("minCapacity") Integer minCapacity,
                          @Param("keyword") String keyword,
                          Pageable pageable);
}
