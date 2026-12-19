package ru.edu.pr10;

import java.util.ArrayList;
import java.util.List;

/** Хранилище бронирований. Бизнес-правил не содержит. */
public class BookingRepository {
    private final List<Booking> data = new ArrayList<>();

    public void save(Booking b) {
        data.add(b);
    }

    public List<Booking> findByRoom(String r) {
        return data.stream().filter(x -> x.roomId().equals(r)).toList();
    }

    /** Общее число бронирований (нужно для проверки «репозиторий не изменился»). */
    public int size() {
        return data.size();
    }
}
