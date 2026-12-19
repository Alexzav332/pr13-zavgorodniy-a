# Практическая работа № 13. Date Time API и проверка пересечения интервалов

Студент: Завгородний Алексей, группа ЭФБО-14-25. Вариант 3.

Сервис бронирования переговорных комнат (Java 17+, только `java.time`).

- Часть А (вариант 3): буфер между бронированиями 10 минут.
- Часть Б (вариант 3): `BookingService.addLongestBooking(room)` – самое продолжительное бронирование.

## Структура

```
src/ru/edu/pr10/   Booking, BookingRepository, BookingService, CsvRunner, Main, SelfCheck
data/sample.csv    расширенный набор room;start;end;expected
diagrams/          activity.dot/.png, class.dot/.png
DECISIONS.md       решения по варианту, ответы на вопросы
REPORT.docx        отчёт
```

## Сборка и запуск

```
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out ru.edu.pr10.SelfCheck        # 29 проверок: 18 базовых + 6 части А + 5 части Б
java -cp out ru.edu.pr10.Main data        # data-driven режим (data/sample.csv)
java -cp out ru.edu.pr10.Main             # интерактивный режим (путь вводится с клавиатуры)
```

Либо `run_selfcheck.sh` / `run_selfcheck.bat`.

Отчёт: [REPORT.docx](REPORT.docx).
