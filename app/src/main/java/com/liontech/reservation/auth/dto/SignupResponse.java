package com.liontech.reservation.auth.dto;

import com.liontech.reservation.user.Role;
import com.liontech.reservation.user.User;

public record SignupResponse(Long id, String email, String name, Role role) {

    public static SignupResponse from(User user) {
        return new SignupResponse(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
