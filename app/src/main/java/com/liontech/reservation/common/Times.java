package com.liontech.reservation.common;

import java.time.LocalDateTime;
import java.time.ZoneId;

public final class Times {

    public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private Times() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(SEOUL);
    }
}
