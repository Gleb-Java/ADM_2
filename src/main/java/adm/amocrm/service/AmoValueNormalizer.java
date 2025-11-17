package adm.amocrm.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

@Service
public class AmoValueNormalizer {

    private static final DateTimeFormatter[] DATE_ONLY = new DateTimeFormatter[] {
            DateTimeFormatter.ISO_LOCAL_DATE,                // yyyy-MM-dd
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd")
    };

    // Поддерживаемые форматы ДАТЫ+ВРЕМЕНИ (без зоны)
    private static final DateTimeFormatter[] DATE_TIME_NO_TZ = new DateTimeFormatter[] {
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    };

    /**
     * Приводит строку к значению для amoCRM:
     *  - "date"/"birthday"  -> Long epochSeconds (начало дня в UTC)
     *  - "date_time"        -> Long epochSeconds
     *  - "number"/"numeric" -> BigDecimal
     *  - иначе              -> исходная строка (trim)
     */
    public Object normalize(String content, String type, Map<String,String> map) {
        if (content == null) return null;
        String v = content.trim();
        if (v.isEmpty()) return null;

        String t = (type == null) ? "" : type.trim().toLowerCase();
        if (t.equals("numeric")) t = "number";

        switch (t) {
            case "date":
            case "birthday":
                return normalizeDateToEpoch(v);      // Long seconds
            case "date_time":
                return normalizeDateTimeToEpoch(v);  // Long seconds
            case "number":
                return normalizeNumber(v);
            case "select":
                return normalizeSelect(v,map);// BigDecimal
            default:
                return v;
        }
    }

    /** date/birthday -> начало дня в UTC (00:00:00Z) в секундах */
    private Long normalizeDateToEpoch(String s) {
        // 1) пробуем чистую дату по известным паттернам
        for (DateTimeFormatter fmt : DATE_ONLY) {
            try {
                LocalDate d = LocalDate.parse(s, fmt);
                return d.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
            } catch (Exception ignore) {}
        }
        // 2) если прилетела дата+время — отрежем время
        int space = s.indexOf(' ');
        if (space > 0) {
            return normalizeDateToEpoch(s.substring(0, space));
        }
        // 3) если пришёл уже Unix timestamp в строке
        if (s.matches("^\\d{9,}$")) { // секунды или миллисекунды
            long val = Long.parseLong(s);
            return (s.length() > 10) ? val / 1000L : val; // если миллисекунды — переведём в секунды
        }
        // 4) если пришло RFC-3339 — возьмём дату
        try {
            Instant inst = Instant.parse(s);
            LocalDate d = LocalDateTime.ofInstant(inst, ZoneOffset.UTC).toLocalDate();
            return d.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        } catch (Exception ignore) {}
        return null;
    }

    /** date_time -> epochSeconds; понимаем ISO/RFC-3339, “dd.MM.yyyy HH:mm[:ss]”, “yyyy-MM-dd HH:mm[:ss]”, unix */
    private Long normalizeDateTimeToEpoch(String s) {
        // 1) уже RFC-3339/ISO-8601 с зоной?
        try {
            Instant inst = Instant.parse(s);
            return inst.getEpochSecond();
        } catch (Exception ignore) {}

        // 2) без зоны: локально парсим и считаем это временем UTC (или задай свою зону)
        for (DateTimeFormatter fmt : DATE_TIME_NO_TZ) {
            try {
                LocalDateTime ldt = LocalDateTime.parse(s, fmt);
                // трактуем как UTC, чтобы не ловить смещения
                return ldt.toInstant(ZoneOffset.UTC).getEpochSecond();
            } catch (Exception ignore) {}
        }

        // 3) только дата — ставим 00:00:00 UTC
        Long epoch = normalizeDateToEpoch(s);
        if (epoch != null) return epoch;

        // 4) unix seconds/millis
        if (s.matches("^\\d{9,}$")) {
            long val = Long.parseLong(s);
            return (s.length() > 10) ? val / 1000L : val;
        }
        return null;
    }

    private BigDecimal normalizeNumber(String s) {
        String v = s.replace(',', '.'); // если вдруг “1234,56”
        if (!v.matches("^-?\\d+(?:\\.\\d+)?$")) return null;
        try { return new BigDecimal(v); } catch (Exception e) { return null; }
    }

    private Long normalizeSelect(String s, Map<String, String> enumNameToId) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String norm = s.trim().toLowerCase(Locale.ROOT);

        // Прямая проверка по ключу
        for (Map.Entry<String, String> e : enumNameToId.entrySet()) {
            if (e.getKey().trim().toLowerCase(Locale.ROOT).equals(norm)) {
                return Long.parseLong(e.getValue());
            }
        }

        // Если не нашли — вернём null
        return null;
    }
}