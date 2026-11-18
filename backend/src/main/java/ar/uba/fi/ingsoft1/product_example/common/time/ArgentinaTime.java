package ar.uba.fi.ingsoft1.product_example.common.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

public final class ArgentinaTime {

    public static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ArgentinaTime() {}

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }

    public static Instant endOfDay(LocalDate date) {
        return date.atTime(LocalTime.MAX).atZone(ZONE).toInstant();
    }

    public static Date dateAtEndOfDay(LocalDate date) {
        return Date.from(endOfDay(date));
    }

    public static LocalDate toLocalDate(Instant instant) {
        return instant.atZone(ZONE).toLocalDate();
    }

    public static String formatDateTime(Instant instant) {
        return instant.atZone(ZONE).format(DATE_TIME_FORMAT);
    }
}
