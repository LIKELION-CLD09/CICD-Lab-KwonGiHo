package com.liontech.reservation.resource;

import com.liontech.reservation.resource.dto.ResourceCreateRequest;
import com.liontech.reservation.resource.dto.ResourceResponse;
import com.liontech.reservation.resource.dto.ResourceStatusRequest;
import com.liontech.reservation.resource.dto.ResourceUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "자원 관리(관리자)", description = "ADMIN 전용")
@RestController
@RequestMapping("/api/admin/resources")
@RequiredArgsConstructor
public class AdminResourceController {

    private final ResourceService resourceService;

    @Operation(summary = "자원 등록 (회의실은 capacity, 장비는 modelName·serialNumber 필수)")
    @PostMapping
    public ResponseEntity<ResourceResponse> create(@Valid @RequestBody ResourceCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.create(request));
    }

    @Operation(summary = "자원 정보 수정")
    @PutMapping("/{id}")
    public ResourceResponse update(@PathVariable Long id, @Valid @RequestBody ResourceUpdateRequest request) {
        return resourceService.update(id, request);
    }

    @Operation(summary = "자원 상태 변경 (AVAILABLE / MAINTENANCE / UNAVAILABLE)")
    @PatchMapping("/{id}/status")
    public ResourceResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ResourceStatusRequest request) {
        return resourceService.changeStatus(id, request.status());
    }

    @Operation(summary = "자원 비활성화 (소프트 삭제, 예약 이력은 유지)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        resourceService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
