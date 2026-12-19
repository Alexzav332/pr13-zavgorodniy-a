package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Неизменяемое бронирование одной комнаты на интервал [start, end).
 * Содержит только данные, без бизнес-логики.
 */
public record Booking(String id, String roomId, LocalDateTime start, LocalDateTime end) {

    /** Длительность вычисляется по абсолютным моментам, поэтому переход через полночь корректен. */
    public Duration duration() {
        return Duration.between(start, end);
    }
}
