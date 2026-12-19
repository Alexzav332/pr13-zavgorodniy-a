package ru.edu.pr10;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Scanner;

/**
 * Точка входа приложения.
 *   java ru.edu.pr10.Main data   – data-driven режим (читает data/sample.csv)
 *   java ru.edu.pr10.Main        – интерактивный режим (путь вводится с клавиатуры)
 * Логика бронирования здесь отсутствует: Main только выбирает режим.
 */
public class Main {

    /** «Сейчас» для демонстрации; передаётся в сервис параметром (R5). */
    static final LocalDateTime DEMO_NOW = LocalDateTime.of(2026, 10, 1, 9, 0);

    public static void main(String[] args) throws IOException {
        BookingService service = new BookingService(new BookingRepository());
        CsvRunner runner = new CsvRunner(service, DEMO_NOW, System.out);

        if (args.length > 0 && args[0].equals("data")) {
            runner.run(Path.of("data", "sample.csv"));
            return;
        }

        System.out.print("Введите путь к CSV-файлу: ");
        Scanner scanner = new Scanner(System.in);
        String line = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (line.isEmpty()) {
            System.out.println("Путь не указан.");
            return;
        }
        Path path = Path.of(line);
        if (!Files.isReadable(path)) {
            System.out.println("Файл не найден или недоступен: " + path);
            return;
        }
        runner.run(path);
    }
}
