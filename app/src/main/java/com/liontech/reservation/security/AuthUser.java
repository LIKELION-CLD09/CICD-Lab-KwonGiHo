package com.liontech.reservation.security;

import com.liontech.reservation.user.Role;

/** 인증된 요청의 사용자 정보(토큰에서 복원). */
public record AuthUser(Long id, Role role) {
}
