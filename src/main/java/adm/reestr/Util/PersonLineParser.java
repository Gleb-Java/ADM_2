package adm.reestr.Util;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PersonLineParser {

    private final LocalNameExtractor nameExtractor; // <-- бин из конфигурации выше
    private static final double LOCAL_FIO_MIN_CONF = 0.60; // порог уверенности локального распознавателя


    // --- Регулярки для «жёстких» полей ---

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("(?i)\\b[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}\\b");

    // СНИЛС: допускаем пробелы и дефисы. Валидируем контрольную сумму
    private static final Pattern SNILS_PATTERN =
            Pattern.compile("\\b(\\d{3})[- ]?(\\d{3})[- ]?(\\d{3})[ -]?(\\d{2})\\b");

    // Телефон РФ: ровно 11 цифр, начинается с +7/7/8, любые разделители
    private static final Pattern PHONE_ANY_PATTERN =
            Pattern.compile("(?<!\\d)(?:\\+?7|8)(?:[\\s()-]*\\d){10}(?!\\d)");

    // ЮИ/ЛД + 1..5 цифр (пробел/дефис опциональны), регистронезависимо, Unicode
    // Границы: перед типом и после номера не должно быть буквы/цифры/подчёркивания
    private static final Pattern UI_LD_WITH_NUM_PATTERN =
            Pattern.compile("(?iu)(?<![\\p{L}\\p{Nd}_])(ЮИ|ЛД)[\\s-]*(\\d{1,5})(?![\\p{L}\\p{Nd}_])");

    // Просто 1..5 цифр отдельно стоящие (если типа нет)
    private static final Pattern ONE_TO_FIVE_DIGIT_NUM_PATTERN =
            Pattern.compile("(?<!\\d)(\\d{1,5})(?!\\d)");

    // ИНН: 10 или 12 цифр, допускаются разделители между цифрами (пробелы/дефисы)
    // матчит последовательности, содержащие 10..12 цифр с возможными пробелами/дефисами
    private static final Pattern INN_PATTERN =
            Pattern.compile("(?<!\\d)(?:\\d[ \\-]*){10,12}(?!\\d)");

    /**
     * Разбор строки: вытаскиваем email, СНИЛС, телефон локально;
     * дополнительно ищем ИНН (10/12), ЮИ/ЛД + 1-5-значный номер (или «голые» 1-5 цифр);
     * номера договоров нормализуются до 5 цифр (дополняются нулями слева);
     * остаток отправляем в DaData /suggest/fio; возвращаем только найденные поля.
     *
     * @param line        входная строка
     * @param dadataToken API-ключ DaData (Authorization: Token <ключ>)
     * @param ignored     не используется (для совместимости со старой сигнатуры)
     */
    public LinkedHashMap<String, String> parseWithDadata(String line, String dadataToken, String ignored) throws Exception {
        if (line == null) line = "";
        String working = line;

        String email = null;
        String snils = null;
        String phonePretty = null;
        String typeLatin = null;  // UI | LD
        String number5 = null;    // 5 цифр
        String inn = null;

        // 1) Email
        Matcher mEmail = EMAIL_PATTERN.matcher(working);
        if (mEmail.find()) {
            email = mEmail.group();
            working = removeSpan(working, mEmail.start(), mEmail.end());
        }

        // 2) СНИЛС
        Matcher mSnils = SNILS_PATTERN.matcher(working);
        while (mSnils.find()) {
            String digits = mSnils.group(1)+mSnils.group(2)+mSnils.group(3)+mSnils.group(4);
            if (isValidSnils(digits)) {
                snils = formatSnils(digits);
                working = removeSpan(working, mSnils.start(), mSnils.end());
                break;
            }
        }

        // 3) Телефон РФ → +7 (XXX) XXX-XX-XX
        Matcher mPhone = PHONE_ANY_PATTERN.matcher(working);
        if (mPhone.find()) {
            String raw = mPhone.group();
            String digits = raw.replaceAll("\\D", "");
            if (digits.length() == 11 && (digits.startsWith("7") || digits.startsWith("8"))) {
                if (digits.startsWith("8")) digits = "7" + digits.substring(1);
                phonePretty = formatPhonePretty(digits);
                working = removeSpan(working, mPhone.start(), mPhone.end());
            }
        }

        // 4) ИНН (10/12)
        Matcher mInn = INN_PATTERN.matcher(working);
        if (mInn.find()) {
            String raw = mInn.group();
            String digits = raw.replaceAll("\\D", "");
            if (digits.length() == 10 || digits.length() == 12) {
                inn = digits;
                working = removeSpan(working, mInn.start(), mInn.end());
            }
        }

        // 5) ЮИ/ЛД + номер (1..5)
        Matcher mUiLd = UI_LD_WITH_NUM_PATTERN.matcher(working);
        if (mUiLd.find()) {
            String ruType = mUiLd.group(1);   // ЮИ / ЛД
            String num    = mUiLd.group(2);   // 1..5 цифр
            typeLatin = mapTypeRuToEn(ruType);
            number5   = padToFive(num);
            working   = removeSpan(working, mUiLd.start(), mUiLd.end());
        } else {
            // 6) «голые» 1..5 цифр как номер (если тип не указан)
            Matcher mNum = ONE_TO_FIVE_DIGIT_NUM_PATTERN.matcher(working);
            if (mNum.find()) {
                number5 = padToFive(mNum.group(1));
                working = removeSpan(working, mNum.start(), mNum.end());
            }
        }

        // 7) Остаток → сначала локальный парсер ФИО, потом (при необходимости) DaData
        String lastName = null, firstName = null, patronymic = null;
        String remainder = working.trim().replaceAll("\\s+", " ");

        double confidence = 0.0;
        String fioSource = null; // "local" или "dadata"

        if (!remainder.isEmpty() && containsLetters(remainder)) {
            // 7.1 Локальный парсер
            LocalNameExtractor.Result local = nameExtractor.extract(remainder);
            if (local != null) {
                lastName   = emptyToNull(local.getLastName());
                firstName  = emptyToNull(local.getFirstName());
                patronymic = emptyToNull(local.getPatronymic());
                confidence = local.getConfidence();
                fioSource  = "local";
            }

            // 7.2 Fallback в DaData при недостаточной уверенности
            // ---------- DADATA FALLBACK ОТКЛЮЧЁН ----------
             if ((lastName == null || firstName == null || confidence < LOCAL_FIO_MIN_CONF) && !isBlank(dadataToken)) {
                 NameParts np = callDadataSuggestFio(remainder, dadataToken);
                 if (np != null) {
                     if (lastName == null)   lastName = emptyToNull(cap(np.surname));
                     if (firstName == null)  firstName = emptyToNull(cap(np.name));
                     if (patronymic == null) patronymic = emptyToNull(cap(np.patronymic));
                     if (fioSource == null || (lastName != null && firstName != null && confidence < LOCAL_FIO_MIN_CONF)) {
                         fioSource = "dadata";
                         confidence = Math.max(confidence, 0.80);
                     }
                 }
             }
            // -----
        }

        // 8) Сбор ответа
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        if (lastName != null)   out.put("lastName", cap(lastName));
        if (firstName != null)  out.put("firstName", cap(firstName));
        if (patronymic != null) out.put("patronymic", cap(patronymic));
        if (snils != null)      out.put("snils", snils);
        if (email != null)      out.put("email", email);
        if (phonePretty != null)out.put("phone", phonePretty);
        if (inn != null)        out.put("inn", inn);
        if (typeLatin != null)  out.put("type", typeLatin);
        if (number5 != null)    out.put("number", number5);

        // Доп. поля для аудита/поиска (по желанию)
        if (fioSource != null)  out.put("fioSource", fioSource);     // "local" | "dadata"
        if (confidence > 0)     out.put("fioConfidence", String.format(Locale.US, "%.2f", confidence));
        if (lastName != null || firstName != null || patronymic != null) {
            String full = String.join(" ", Arrays.asList(
                    lastName == null ? "" : cap(lastName),
                    firstName == null ? "" : cap(firstName),
                    patronymic == null ? "" : cap(patronymic)
            )).trim().replaceAll("\\s+"," ");
            out.put("fullNameRaw", full);
            out.put("fullNameNorm", LocalNameExtractor.normalizeForIndex(full));
        }

        return out;
    }

    private static String formatPhonePretty(String digits11) {
        if (digits11 == null || !digits11.matches("\\d{11}")) return null;
        // гарантируем "7" в начале
        String d = digits11.startsWith("8") ? "7" + digits11.substring(1) : digits11;
        String a = d.substring(1, 4);
        String b = d.substring(4, 7);
        String c = d.substring(7, 9);
        String e = d.substring(9, 11);
        return "+7 (" + a + ") " + b + "-" + c + "-" + e;
    }

    // === DaData SUGGEST FIO ===
    private static NameParts callDadataSuggestFio(String query, String token) throws Exception {
        String url = "https://suggestions.dadata.ru/suggestions/api/4_1/rs/suggest/fio";
        String body = "{\"query\":\"" + escapeJson(query) + "\",\"count\":1}";

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .header("Authorization", "Token " + token)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = HttpClient.newHttpClient()
                .send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        if (resp.statusCode() != 200) {
            throw new RuntimeException("DaData suggest error: HTTP " + resp.statusCode() + " — " + resp.body());
        }

        String json = resp.body();
        // Достаём блок "data" первой подсказки и берём из него фамилию/имя/отчество
        Matcher mData = Pattern.compile(
                "\"suggestions\"\\s*:\\s*\\[\\s*\\{.*?\"data\"\\s*:\\s*\\{(.*?)\\}\\s*\\}",
                Pattern.DOTALL
        ).matcher(json);
        if (!mData.find()) return null;

        String data = mData.group(1);
        String surname = extractJsonString(data, "\"surname\"\\s*:\\s*\"(.*?)\"");
        String name = extractJsonString(data, "\"name\"\\s*:\\s*\"(.*?)\"");
        String patronymic = extractJsonString(data, "\"patronymic\"\\s*:\\s*\"(.*?)\"");

        if (isBlank(surname) && isBlank(name) && isBlank(patronymic)) return null;
        return new NameParts(surname, name, patronymic);
    }

    // === СНИЛС ===
    private static boolean isValidSnils(String digits11) {
        if (digits11 == null || !digits11.matches("\\d{11}")) return false;
        String firstNine = digits11.substring(0, 9);
        int control = Integer.parseInt(digits11.substring(9));
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            int d = firstNine.charAt(i) - '0';
            sum += d * (9 - i); // веса 9..1
        }
        int calc;
        if (sum < 100) calc = sum;
        else if (sum == 100 || sum == 101) calc = 0;
        else {
            calc = sum % 101;
            if (calc == 100) calc = 0;
        }
        return control == calc;
    }

    private static String formatSnils(String digits11) {
        return digits11.substring(0, 3) + "-" + digits11.substring(3, 6) + "-" +
                digits11.substring(6, 9) + " " + digits11.substring(9);
    }

    // === Вспомогательные ===

    private static String removeSpan(String s, int start, int end) {
        return (s.substring(0, start) + " " + s.substring(end)).replaceAll("\\s+", " ").trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static boolean containsLetters(String s) {
        return s != null && s.matches(".*\\p{L}.*");
    }

    private static String emptyToNull(String s) {
        return isBlank(s) ? null : s;
    }

    private static String cap(String w) {
        if (isBlank(w)) return w;
        String lower = w.toLowerCase(new Locale("ru", "RU"));
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '\"': sb.append("\\\""); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String extractJsonString(String json, String regex) {
        if (json == null) return null;
        Matcher m = Pattern.compile(regex, Pattern.DOTALL).matcher(json);
        if (m.find()) {
            String val = m.group(1);
            return val.replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return null;
    }

    private static String mapTypeRuToEn(String ru) {
        if (ru == null) return null;
        // Приводим к верхнему регистру в русской локали
        String u = ru.toUpperCase(new Locale("ru", "RU"));
        return switch (u) {
            case "ЮИ" -> "UI";
            case "ЛД" -> "LD";
            default -> null;
        };
    }

    // Нормализация номера договора — дополняем слева нулями до 5 цифр
    private static String padToFive(String rawDigits) {
        if (rawDigits == null) return null;
        String digits = rawDigits.replaceAll("\\D", "");
        if (digits.isEmpty()) return null;
        try {
            int val = Integer.parseInt(digits);
            return String.format("%05d", val);
        } catch (NumberFormatException ex) {
            // на случай сверхдлинных значений — возвращаем null
            return null;
        }
    }

    // Внутренний DTO для ФИО
    private static final class NameParts {
        final String surname;
        final String name;
        final String patronymic;
        NameParts(String surname, String name, String patronymic) {
            this.surname = surname;
            this.name = name;
            this.patronymic = patronymic;
        }
    }
}
