package com.hospital.management.common.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public final class HospitalClock {
    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private HospitalClock() {}

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }
}
