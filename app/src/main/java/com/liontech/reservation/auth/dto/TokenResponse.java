package com.liontech.reservation.auth.dto;

import com.liontech.reservation.user.Role;
import com.liontech.reservation.user.User;

public record TokenResponse(String accessToken, String tokenType, Role role, String name) {

    public static TokenResponse bearer(String accessToken, User user) {
        return new TokenResponse(accessToken, "Bearer", user.getRole(), user.getName());
    }
}
