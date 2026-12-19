package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Запускаемая точка входа с unit-проверками: 18 базовых (с учётом варианта 3)
 * + проверки части А (буфер 10 минут) и части Б (addLongestBooking).
 */
public class SelfCheck {

    private static int pass = 0;
    private static int fail = 0;

    static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 1, 9, 0);

    static LocalDateTime t(int h, int m) {
        return LocalDateTime.of(2026, 10, 1, h, m);
    }

    static void check(String name, boolean condition) {
        if (condition) {
            pass++;
            System.out.println("PASS  " + name);
        } else {
            fail++;
            System.out.println("FAIL  " + name);
        }
    }

    /** Возвращает true, если действие выбросило IllegalArgumentException с сообщением, начинающимся с prefix. */
    static boolean throwsIae(Runnable action, String prefix) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException e) {
            return e.getMessage() != null && e.getMessage().startsWith(prefix);
        }
    }

    static BookingService freshService(BookingRepository repo) {
        return new BookingService(repo);
    }

    public static void main(String[] args) {
        baseChecks();
        partAChecks();
        partBChecks();

        System.out.println("-----------------------------------");
        System.out.printf("Итого: PASS = %d, FAIL = %d, всего = %d%n", pass, fail, pass + fail);
        if (fail > 0) {
            System.exit(1);
        }
    }

    // ---------------- 18 базовых проверок ----------------
    static void baseChecks() {
        // 1-2 Booking
        Booking b = new Booking("B-01", "R1", t(10, 0), t(11, 0));
        check("01 Booking: record создан, duration() > 0", b.duration().compareTo(Duration.ZERO) > 0
                && b.duration().toMinutes() == 60);
        check("02 Booking: accessor-методы возвращают переданные значения",
                b.id().equals("B-01") && b.roomId().equals("R1") && b.start().equals(t(10, 0)) && b.end().equals(t(11, 0)));

        BookingService s = freshService(new BookingRepository());
        // 3-6 overlaps
        check("03 overlaps: интервалы не пересекаются -> false", !s.overlaps(b, t(13, 0), t(14, 30)));
        check("04 overlaps: частичное пересечение -> true", s.overlaps(b, t(10, 30), t(11, 30)));
        check("05 overlaps: касание endA == startB -> false (R4)",
                !s.overlaps(b, t(11, 0), t(12, 0)) && !s.overlaps(b, t(9, 0), t(10, 0)));
        check("06 overlaps: полное вложение нового в существующее -> true", s.overlaps(b, t(10, 15), t(10, 45)));

        // 7-9 isAvailable
        BookingRepository repo = new BookingRepository();
        BookingService svc = freshService(repo);
        check("07 isAvailable: комната свободна -> true", svc.isAvailable("R1", t(10, 0), t(11, 0)));
        svc.book("B-01", "R1", t(10, 0), t(11, 0), NOW);
        check("08 isAvailable: комната занята -> false", !svc.isAvailable("R1", t(10, 30), t(11, 30)));
        int before = repo.size();
        svc.isAvailable("R1", t(13, 0), t(14, 0));
        svc.isAvailable("R1", t(10, 30), t(11, 30));
        check("09 isAvailable: репозиторий не изменился", repo.size() == before);

        // 10-18 book
        BookingRepository r2 = new BookingRepository();
        BookingService bs = freshService(r2);
        Booking created = bs.book("B-01", "R1", t(10, 0), t(11, 0), NOW);
        check("10 book: корректное бронирование создано и сохранено",
                created != null && r2.size() == 1 && r2.findByRoom("R1").contains(created));
        check("11 book: end <= start -> R1",
                throwsIae(() -> bs.book("X", "R9", t(14, 0), t(14, 0), NOW), "R1")
                        && throwsIae(() -> bs.book("X", "R9", t(14, 0), t(13, 0), NOW), "R1"));
        check("12 book: 14 минут -> R2", throwsIae(() -> bs.book("X", "R9", t(13, 0), t(13, 14), NOW), "R2"));
        check("13 book: 9 часов -> R2", throwsIae(() -> bs.book("X", "R9", t(13, 0), t(22, 0), NOW), "R2"));
        check("14 book: ровно 15 минут -> успех (граница включена)",
                bs.book("B-15", "R3", t(13, 0), t(13, 15), NOW) != null);
        check("15 book: ровно 8 часов -> успех (граница включена)",
                bs.book("B-8H", "R4", t(10, 0), t(18, 0), NOW) != null);
        check("16 book: start в прошлом -> R5",
                throwsIae(() -> bs.book("X", "R9", LocalDateTime.of(2020, 1, 1, 10, 0),
                        LocalDateTime.of(2020, 1, 1, 11, 0), NOW), "R5"));
        check("17 book: конфликт с существующим -> R3",
                throwsIae(() -> bs.book("X", "R1", t(10, 30), t(11, 30), NOW), "R3"));
        // Ожидание обновлено вариантом 3: касание без зазора теперь запрещено, нужен зазор >= 10 минут.
        check("18 book: интервал с зазором ровно в буфер (10 мин) -> успех; вплотную -> отказ",
                bs.book("B-02", "R1", t(11, 10), t(12, 10), NOW) != null
                        && throwsIae(() -> bs.book("X", "R1", t(12, 10), t(13, 0), NOW), "R3"));
    }

    // ---------------- Часть А: буфер 10 минут ----------------
    static void partAChecks() {
        BookingRepository repo = new BookingRepository();
        BookingService s = freshService(repo);
        s.book("A-1", "R1", t(11, 0), t(12, 0), NOW);

        check("A1 буфер: 12:05–13:00 отклоняется (зазор 5 < 10)",
                throwsIae(() -> s.book("X", "R1", t(12, 5), t(13, 0), NOW), "R3: room is not available"));
        check("A2 буфер: 12:10–13:00 допустимо (зазор ровно 10)",
                s.book("A-2", "R1", t(12, 10), t(13, 0), NOW) != null);
        check("A3 буфер: перед существующей 10:00–10:55 отклоняется, 10:00–10:50 допустимо",
                throwsIae(() -> s.book("X", "R1", t(10, 0), t(10, 55), NOW), "R3")
                        && s.book("A-3", "R1", t(10, 0), t(10, 50), NOW) != null);
        check("A4 буфер: isAvailable учитывает буфер и не меняет репозиторий",
                !s.isAvailable("R1", t(13, 5), t(14, 0)) && s.isAvailable("R1", t(13, 10), t(14, 0))
                        && repo.size() == 3);
        check("A5 буфер: другая комната буфером не затронута",
                s.book("A-4", "R2", t(12, 0), t(13, 0), NOW) != null);
        check("A6 overlaps остаётся чистым R3: касание по-прежнему false",
                !s.overlaps(new Booking("Z", "R1", t(11, 0), t(12, 0)), t(12, 0), t(13, 0)));
    }

    // ---------------- Часть Б: addLongestBooking ----------------
    static void partBChecks() {
        BookingRepository repo = new BookingRepository();
        BookingService s = freshService(repo);

        check("B1 addLongestBooking: нет бронирований -> Optional.empty()",
                s.addLongestBooking("R1").isEmpty());

        s.book("L-1", "R1", t(9, 0), t(10, 0), NOW);   // 60 мин
        s.book("L-2", "R1", t(11, 0), t(13, 0), NOW);  // 120 мин
        s.book("L-3", "R1", t(14, 0), t(15, 0), NOW);  // 60 мин
        s.book("L-9", "R2", t(9, 0), t(17, 0), NOW);   // 8 часов в другой комнате
        Optional<Booking> longest = s.addLongestBooking("R1");
        check("B2 addLongestBooking: возвращает самое длинное бронирование комнаты",
                longest.isPresent() && longest.get().id().equals("L-2"));

        s.book("L-4", "R1", t(16, 0), t(18, 0), NOW);  // тоже 120 мин
        check("B3 addLongestBooking: при равенстве – первое по порядку хранения",
                s.addLongestBooking("R1").get().id().equals("L-2"));

        int size = repo.size();
        s.addLongestBooking("R1");
        check("B4 addLongestBooking: репозиторий только читается; чужая комната не мешает",
                repo.size() == size && s.addLongestBooking("R2").get().id().equals("L-9"));
        check("B5 addLongestBooking: null вместо комнаты -> IllegalArgumentException",
                throwsIae(() -> s.addLongestBooking(null), "Arguments"));
    }
}
