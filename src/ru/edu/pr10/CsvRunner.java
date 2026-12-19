package ru.edu.pr10;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Чтение CSV (room;start;end[;expected]) и прогон строк через BookingService.
 * Один и тот же сервис используется и в data-driven, и в интерактивном режиме.
 */
public class CsvRunner {

    /** Итог прогона файла. */
    public record Result(int created, int rejected, int malformed, int mismatches) { }

    private final BookingService service;
    private final LocalDateTime now;
    private final PrintStream out;

    public CsvRunner(BookingService service, LocalDateTime now, PrintStream out) {
        this.service = service;
        this.now = now;
        this.out = out;
    }

    public Result run(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int created = 0, rejected = 0, malformed = 0, mismatches = 0, seq = 0;

        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = stripComment(lines.get(i)).trim();
            if (line.isEmpty()) {
                continue; // пустые строки и строки-комментарии пропускаются
            }
            if (i == 0 && line.toLowerCase().startsWith("room;")) {
                continue; // заголовок
            }
            String[] f = line.split(";", -1);
            if (f.length != 3 && f.length != 4) {
                out.printf("line %d: MALFORMED (expected 3 or 4 fields, got %d)%n", lineNo, f.length);
                malformed++;
                continue;
            }
            String room = f[0].trim();
            String expected = f.length == 4 ? f[3].trim() : "";
            if (room.isEmpty()) {
                out.printf("line %d: MALFORMED (empty room)%n", lineNo);
                malformed++;
                continue;
            }
            LocalDateTime start, end;
            try {
                start = LocalDateTime.parse(f[1].trim());
                end = LocalDateTime.parse(f[2].trim());
            } catch (DateTimeParseException e) {
                out.printf("line %d: MALFORMED (bad date: %s)%n", lineNo, e.getParsedString());
                malformed++;
                continue;
            }

            String id = String.format("B-%02d", ++seq);
            boolean ok;
            String message = "";
            try {
                service.book(id, room, start, end, now);
                ok = true;
                created++;
                out.printf("line %d: OK    %s %s - %s%n", lineNo, room, start, end);
            } catch (IllegalArgumentException e) {
                ok = false;
                message = e.getMessage();
                rejected++;
                out.printf("line %d: FAIL  %s %s - %s  -> %s%n", lineNo, room, start, end, message);
            }
            if (!expected.isEmpty() && !matches(expected, ok, message)) {
                mismatches++;
                out.printf("        ^ MISMATCH: expected '%s'%n", expected);
            }
        }
        out.printf("Created: %d, rejected: %d, malformed: %d, mismatches: %d%n",
                created, rejected, malformed, mismatches);
        return new Result(created, rejected, malformed, mismatches);
    }

    /** expected: "OK" либо "FAIL" / "FAIL:R3" (необязательный код правила). */
    private static boolean matches(String expected, boolean ok, String message) {
        String e = expected.toUpperCase();
        if (e.equals("OK")) {
            return ok;
        }
        if (!e.startsWith("FAIL") || ok) {
            return false;
        }
        int colon = e.indexOf(':');
        return colon < 0 || message.startsWith(e.substring(colon + 1).trim());
    }

    private static String stripComment(String s) {
        int h = s.indexOf('#');
        return h < 0 ? s : s.substring(0, h);
    }
}
