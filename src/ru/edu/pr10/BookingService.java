package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Бизнес-правила бронирования переговорных комнат.
 * <ul>
 *   <li>R1 – окончание строго позже начала;</li>
 *   <li>R2 – длительность от 15 минут до 8 часов (границы включены);</li>
 *   <li>R3 – конфликт: startA &lt; endB &amp;&amp; startB &lt; endA;</li>
 *   <li>R4 – касание границ (endA == startB) не конфликт (следствие строгих неравенств);</li>
 *   <li>R5 – нельзя бронировать в прошлом относительно переданного now.</li>
 * </ul>
 * Вариант 3, часть А: буфер между бронированиями {@link #BUFFER} = 10 минут.
 * Вариант 3, часть Б: {@link #addLongestBooking(String)}.
 */
public class BookingService {

    /** Все пороги сосредоточены здесь – изменение правила затрагивает только эти константы. */
    static final Duration MIN_DURATION = Duration.ofMinutes(15);
    static final Duration MAX_DURATION = Duration.ofHours(8);
    /** Вариант 3, часть А: буфер между бронированиями (было 0 минут). */
    static final Duration BUFFER = Duration.ofMinutes(10);

    static final String MSG_R1 = "R1: end must be after start";
    static final String MSG_R2 = "R2: duration must be between 15 minutes and 8 hours";
    static final String MSG_R3 = "R3: room is not available";
    static final String MSG_R5 = "R5: booking cannot start in the past";

    private final BookingRepository repo;

    public BookingService(BookingRepository r) {
        repo = r;
    }

    /**
     * Координатор: валидация (R1, R2, R5) -> проверка пересечения (R3, R4)
     * -> проверка буфера (вариант 3) -> создание и сохранение.
     *
     * @throws IllegalArgumentException с указанием нарушенного правила
     */
    public Booking book(String id, String room, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        requireNotNull(id, room, start, end, now);
        validateInterval(start, end, now);

        for (Booking existing : repo.findByRoom(room)) {
            if (overlaps(existing, start, end)) {
                throw new IllegalArgumentException(MSG_R3);
            }
            if (violatesBuffer(existing, start, end)) {
                throw new IllegalArgumentException(MSG_R3);
            }
        }

        Booking created = new Booking(id, room, start, end);
        repo.save(created);
        return created;
    }

    /** Свободна ли комната на интервале (с учётом буфера). Репозиторий только читается. */
    public boolean isAvailable(String room, LocalDateTime start, LocalDateTime end) {
        requireNotNull(room, start, end);
        for (Booking existing : repo.findByRoom(room)) {
            if (overlaps(existing, start, end) || violatesBuffer(existing, start, end)) {
                return false; // первый же конфликт прекращает проверку
            }
        }
        return true;
    }

    /** R3/R4: одна логическая формула со строгими неравенствами. */
    boolean overlaps(Booking b, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(b.end()) && b.start().isBefore(end);
    }

    /**
     * Часть А: зазор до существующего бронирования меньше BUFFER.
     * Это то же пересечение, но существующий интервал расширен на буфер в обе стороны.
     * Условия объединены конъюнкцией (&&), а не дизъюнкцией.
     */
    boolean violatesBuffer(Booking b, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(b.end().plus(BUFFER)) && b.start().minus(BUFFER).isBefore(end);
    }

    /**
     * Часть Б: самое продолжительное бронирование комнаты.
     * При равных длительностях возвращается первое по порядку хранения.
     */
    public Optional<Booking> addLongestBooking(String room) {
        requireNotNull(room);
        Booking longest = null;
        for (Booking b : repo.findByRoom(room)) {
            if (longest == null || b.duration().compareTo(longest.duration()) > 0) {
                longest = b;
            }
        }
        return Optional.ofNullable(longest);
    }

    // ---- private helpers -------------------------------------------------

    /** Узел activity-диаграммы «Проверить границы времени»: R1, R2, R5. */
    private void validateInterval(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException(MSG_R1);
        }
        Duration d = Duration.between(start, end);
        if (d.compareTo(MIN_DURATION) < 0 || d.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException(MSG_R2);
        }
        if (start.isBefore(now)) {
            throw new IllegalArgumentException(MSG_R5);
        }
    }

    private static void requireNotNull(Object... values) {
        for (Object v : values) {
            if (v == null) {
                throw new IllegalArgumentException("Arguments must not be null");
            }
        }
    }
}
