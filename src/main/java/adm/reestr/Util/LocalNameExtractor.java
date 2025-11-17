package adm.reestr.Util;

import lombok.Getter;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Извлечение ФИО из «остатка строки» (после удаления email/тел/СНИЛС/ИНН).
 * Без определения пола и без внешних API. Подходит для матчинга "платёж ↔ договор".
 *
 * Алгоритм:
 * 1) Нормализация текста → токенизация (слова с дефисом).
 * 2) Фильтр служебных токенов (NOISE) + отсев инициалов.
 * 3) Пытаемся жадно слева-направо (варианты: сначала Имя, либо сначала Фамилия).
 * 4) Если уверенность низкая — fallback к шаблонам L F (P?) и F L (P?).
 * 5) Возвращаем last/first/(patronymic?), fullNameNorm для индекса и confidence 0..1.
 */
@Service
public class LocalNameExtractor {





    /* ========= Публичный DTO результата ========= */

    @Getter
    public static final class Result {
        private final String lastName;       // "Иванов"
        private final String firstName;      // "Петр"
        private final String patronymic;     // "Сергеевич" или null
        private final String fullNameRaw;    // красивый вид: "Иванов Петр Сергеевич"
        private final String fullNameNorm;   // для индекса/поиска: "иванов петр сергеевич"
        private final double confidence;     // 0..1
        private final String source;         // "local"

        public Result(String ln, String fn, String pn, double conf) {
            this.lastName = ln;
            this.firstName = fn;
            this.patronymic = pn;
            this.fullNameRaw = joinNonEmpty(" ", ln, fn, pn);
            this.fullNameNorm = normalizeForIndex(this.fullNameRaw);
            this.confidence = conf;
            this.source = "local";
        }

        @Override public String toString() {
            return "Result{raw='%s', norm='%s', conf=%.2f}"
                    .formatted(fullNameRaw, fullNameNorm, confidence);
        }
    }

    /* ========= Интерфейс словаря и простая реализация ========= */

    /** Словарь имён/фамилий (нормализованные формы: нижний регистр, ё→е). */
    public interface NameLexicon {
        boolean hasLastName(String normalized);
        boolean hasFirstName(String normalized);
        Set<String> lastNames();   // для фуззи
        Set<String> firstNames();  // для фуззи
    }

    /** Пример простой in-memory реализации словаря. Замените на свою (из БД). */
    public static final class SimpleLexicon implements NameLexicon {
        private final Set<String> ln = new HashSet<>();
        private final Set<String> fn = new HashSet<>();
        public SimpleLexicon(Set<String> lastNames, Set<String> firstNames) {
            if (lastNames != null)  lastNames.forEach(s -> { var n = normWord(s); if (!n.isEmpty()) ln.add(n); });
            if (firstNames != null) firstNames.forEach(s -> { var n = normWord(s); if (!n.isEmpty()) fn.add(n); });
        }
        @Override public boolean hasLastName(String n)   { return ln.contains(n); }
        @Override public boolean hasFirstName(String n)  { return fn.contains(n); }
        @Override public Set<String> lastNames()         { return ln; }
        @Override public Set<String> firstNames()        { return fn; }
    }

    /* ========= Настройки/веса и пороги ========= */

    // веса для скоринга
    private static final int W_LAST_EXACT   = 4;
    private static final int W_FIRST_EXACT  = 3;
    private static final int W_PATR_SUFFIX  = 3; // отчество по суффиксу
    private static final int W_LAST_FUZZY   = 2; // фуззи ≤1
    private static final int W_FIRST_FUZZY  = 2;
    private static final int W_TITLE_CASE   = 1; // первая буква заглавная

    // нормировка (грубая «шапка» баллов)
    private static final double MAX_SCORE_TEMPLATE = 14.0;
    private static final double MAX_SCORE_GREEDY   = 8.0;

    // порог уверенности, чтобы принять жадное решение без fallback
    private static final double GREEDY_ACCEPT = 0.75;

    // регэкспы
    private static final Pattern TOKEN_RE  = Pattern.compile("[\\p{L}]+(?:-[\\p{L}]+)*", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern INITIALS  = Pattern.compile("^[А-ЯA-Z]\\.?(?:[А-ЯA-Z]\\.?)?$");

    private final NameLexicon lexicon;

    public LocalNameExtractor(NameLexicon lexicon) {
        this.lexicon = Objects.requireNonNull(lexicon);
    }

    /* ========= Публичный API ========= */

    /** Главный метод: извлечь ФИО из «остатка» строки. Может вернуть null, если ничего достоверного нет. */
    public Result extract(String remainderRaw) {
        if (remainderRaw == null || remainderRaw.isBlank()) return null;

        String text = normalizeLine(remainderRaw);

        // <<< НОВОЕ: не ищем, если букв меньше 3
        if (lettersOnlyLen(text) < 3) return null;

        List<Token> toks = tokenize(text);
        if (toks.isEmpty()) return null;

        toks = filterAndPickTop(toks, 4);
        if (toks.isEmpty()) return null;

        // <<< уже добавлял: single-token fallback
        if (toks.size() == 1) {
            Result single = singleTokenFallback(toks.get(0));
            if (single != null) return single;
        }

        Result greedy = greedyLeftToRight(toks);
        if (greedy != null && greedy.getConfidence() >= GREEDY_ACCEPT) return greedy;

        Result best = fallbackTemplates(toks);
        return best != null ? best : greedy;
    }

    private static int lettersOnlyLen(String s) {
        if (s == null) return 0;
        String onlyLetters = s.replaceAll("[^\\p{L}]+", "");
        return onlyLetters.length();
    }

    private Result singleTokenFallback(Token x) {
        String q = x.norm;

        // точные из словаря
        if (lexicon.hasFirstName(q)) {
            return new Result(null, prettify(x.raw), null, 0.80);
        }
        if (lexicon.hasLastName(q)) {
            return new Result(prettify(x.raw), null, null, 0.70);
        }
        if (looksLikePatronymic(q)) {
            return new Result(null, null, prettify(x.raw), 0.60);
        }

        // <<< НОВОЕ: подстроки, если запрос не короче 3 букв
        if (q.length() >= 3) {
            String bestFirst = bestSubstringMatch(lexicon.firstNames(), q);
            if (bestFirst != null) {
                return new Result(null, prettify(bestFirst), null, 0.70);
            }
            String bestLast = bestSubstringMatch(lexicon.lastNames(), q);
            if (bestLast != null) {
                return new Result(prettify(bestLast), null, null, 0.65);
            }
        }

        // лёгкий фуззи как раньше (≤1 опечатка)
        if (nearInDict(q, lexicon.firstNames())) {
            return new Result(null, prettify(x.raw), null, 0.65);
        }
        if (nearInDict(q, lexicon.lastNames())) {
            return new Result(prettify(x.raw), null, null, 0.60);
        }
        return null;
    }

    private String bestSubstringMatch(Set<String> dict, String q) {
        if (dict == null || dict.isEmpty() || q == null || q.isEmpty()) return null;

        // сначала префиксы
        String best = null;
        for (String d : dict) {
            if (d.startsWith(q)) {
                if (best == null || d.length() < best.length() || (d.length() == best.length() && d.compareTo(best) < 0)) {
                    best = d;
                }
            }
        }
        if (best != null) return best;

        // затем просто "содержит"
        for (String d : dict) {
            if (d.contains(q)) {
                if (best == null || d.length() < best.length() || (d.length() == best.length() && d.compareTo(best) < 0)) {
                    best = d;
                }
            }
        }
        return best;
    }

    /* ========= Жадный проход + шаблонный fallback ========= */

    // пробуем оба порядка и берём лучший
    private Result greedyLeftToRight(List<Token> t) {
        Result a = greedyOrder(t, /*preferFirst=*/true);   // сначала ИМЯ
        Result b = greedyOrder(t, /*preferFirst=*/false);  // сначала ФАМИЛИЯ
        if (a == null) return b;
        if (b == null) return a;
        return a.getConfidence() >= b.getConfidence() ? a : b;
    }

    // жадный проход слева-направо: пытаемся забрать Имя/Фамилию/Отчество по очереди
    private Result greedyOrder(List<Token> t, boolean preferFirst) {
        String last=null, first=null, patr=null;
        int score=0;

        for (Token x : t) {
            Detected dLast  = isLast(x);
            Detected dFirst = isFirst(x);
            Detected dPatr  = isPatronymic(x);

            // отчество обычно не первым: если уверенный суффикс и оно ещё пусто — берём
            if (patr==null && dPatr.yes && dPatr.weight>=1) {
                // старайся не ставить отчество первым токеном в целом ФИО (не строго)
                patr = prettify(x.raw); score += 1 + dPatr.weight; continue;
            }

            if (preferFirst) {
                if (first==null && dFirst.yes) { first = prettify(x.raw); score += 1 + dFirst.weight; continue; }
                if (last==null  && dLast.yes)  { last  = prettify(x.raw); score += 1 + dLast.weight;  continue; }
            } else {
                if (last==null  && dLast.yes)  { last  = prettify(x.raw); score += 1 + dLast.weight;  continue; }
                if (first==null && dFirst.yes) { first = prettify(x.raw); score += 1 + dFirst.weight; continue; }
            }
            // иначе пропускаем токен как неуверенный/лишний
        }

        if (first==null || last==null) return null;
        double conf = Math.min(1.0, score / MAX_SCORE_GREEDY);
        return new Result(last, first, patr, conf);
    }

    // перебор L F (P?) и F L (P?), ограничиваемся первыми n токенами
    private Result fallbackTemplates(List<Token> t) {
        Result best = null;
        int n = Math.min(4, t.size());

        for (int i=0;i<n;i++) for (int j=0;j<n;j++) {
            if (i==j) continue;
            Token L = t.get(i), F = t.get(j);

            // без отчества
            best = pickBetter(best, scoreTemplateCandidate(L, F, null));
            best = pickBetter(best, scoreTemplateCandidate(F, L, null)); // перестановка

            // с отчеством
            for (int k=0;k<n;k++) {
                if (k==i || k==j) continue;
                Token P = t.get(k);
                best = pickBetter(best, scoreTemplateCandidate(L, F, P));
                best = pickBetter(best, scoreTemplateCandidate(F, L, P));
            }
        }
        return best;
    }

    private Result pickBetter(Result a, Result b) {
        if (b == null) return a;
        if (a == null) return b;
        return b.getConfidence() > a.getConfidence() ? b : a;
    }

    /* ========= Детекторы (isLast/isFirst/isPatronymic) с «весом» ========= */

    private static final class Detected {
        final boolean yes; final int weight;
        Detected(boolean yes, int weight){ this.yes=yes; this.weight=weight; }
        static Detected no(){ return new Detected(false,0); }
        static Detected yes(int w){ return new Detected(true,w); }
    }

    private Detected isLast(Token t) {
        if (lexicon.hasLastName(t.norm))             return Detected.yes(2); // точное
        if (nearInDict(t.norm, lexicon.lastNames())) return Detected.yes(1); // фуззи ≤1
        return Detected.no();
    }

    private Detected isFirst(Token t) {
        if (t.isInitials) return Detected.no(); // инициалы не считаем «именем»
        if (lexicon.hasFirstName(t.norm))              return Detected.yes(2);
        if (nearInDict(t.norm, lexicon.firstNames()))  return Detected.yes(1);
        return Detected.no();
    }

    private Detected isPatronymic(Token t) {
        if (looksLikePatronymic(t.norm)) return Detected.yes(1);
        return Detected.no();
    }

    /* ========= Скоринг кандидата для шаблонов ========= */

    private Result scoreTemplateCandidate(Token L, Token F, Token P) {
        int s=0;

        Detected dL = isLast(L);   if (!dL.yes) return null; else s += 1 + dL.weight;
        Detected dF = isFirst(F);  if (!dF.yes) return null; else s += 1 + dF.weight;

        if (P != null) {
            Detected dP = isPatronymic(P);
            if (dP.yes) s += dP.weight;
        }

        // бонусы за красивую капитализацию
        if (L.isTitle) s += W_TITLE_CASE;
        if (F.isTitle) s += W_TITLE_CASE;
        if (P != null && P.isTitle) s += W_TITLE_CASE;

        double conf = Math.min(1.0, s / MAX_SCORE_TEMPLATE);
        return new Result(prettify(L.raw), prettify(F.raw), P==null?null:prettify(P.raw), conf);
    }

    /* ========= Токены, нормализация и отбор ========= */

    private static final class Token {
        final String raw;     // исходный текст токена
        final String norm;    // нормализовано (нижний регистр, ё→е)
        final boolean isTitle;// начинается с заглавной?
        final boolean isInitials; // "И." или "И.О."
        Token(String raw, String norm, boolean isTitle, boolean isInitials) {
            this.raw = raw; this.norm = norm; this.isTitle = isTitle; this.isInitials = isInitials;
        }
    }

    private List<Token> tokenize(String line) {
        var m = TOKEN_RE.matcher(line);
        List<Token> out = new ArrayList<>();
        while (m.find()) {
            String raw = m.group();
            String norm = normWord(raw);
            if (norm.isEmpty()) continue;
            out.add(new Token(raw, norm, isTitleCase(raw), INITIALS.matcher(raw).matches()));
        }
        return out;
    }

    // фильтр шума + сортировка по «именности» + топ-k
    private List<Token> filterAndPickTop(List<Token> toks, int k) {
        List<Token> xs = new ArrayList<>(toks.size());
        for (Token t : toks) {
            if (isNoise(t.norm)) continue;
            xs.add(t);
        }
        if (xs.isEmpty()) return xs;

        xs.sort(Comparator.comparingInt(this::nameyScore).reversed());
        return xs.size() > k ? new ArrayList<>(xs.subList(0, k)) : xs;
    }

    private int nameyScore(Token t) {
        int s = 0;
        if (t.raw.length() >= 3) s++;
        if (t.isTitle) s++;
        if (lexicon.hasFirstName(t.norm) || lexicon.hasLastName(t.norm)) s += 2;
        if (looksLikePatronymic(t.norm)) s += 2;
        return s;
    }

    /* ========= Эвристики/фуззи ========= */

    private boolean looksLikePatronymic(String w) {
        return w.endsWith("ович") || w.endsWith("евич") || w.endsWith("ич")
                || w.endsWith("овна") || w.endsWith("евна") || w.endsWith("ична") || w.endsWith("инична");
    }

    private boolean nearInDict(String w, Set<String> dict) {
        // префильтры: первая буква совпадает, длина ±1, Левенштейн ≤1
        for (String d : dict) {
            if (d.isEmpty() || w.isEmpty()) continue;
            if (d.charAt(0) != w.charAt(0)) continue;
            int dl = d.length(), wl = w.length();
            if (Math.abs(dl - wl) > 1) continue;
            if (levenshteinLe1(d, w)) return true;
        }
        return false;
    }

    // быстрый тест "расстояние Левенштейна ≤ 1"
    private boolean levenshteinLe1(String a, String b) {
        if (a.equals(b)) return true;
        int la = a.length(), lb = b.length();
        if (Math.abs(la - lb) > 1) return false;

        if (la == lb) { // одна замена
            int diff = 0;
            for (int i = 0; i < la; i++)
                if (a.charAt(i) != b.charAt(i) && ++diff > 1) return false;
            return true;
        } else { // одно добавление/удаление
            String s = la < lb ? a : b, t = la < lb ? b : a; // |t| = |s|+1
            int i = 0, j = 0, diff = 0;
            while (i < s.length() && j < t.length()) {
                if (s.charAt(i) == t.charAt(j)) { i++; j++; }
                else { if (++diff > 1) return false; j++; }
            }
            return true;
        }
    }

    /* ========= Нормализация/утилиты ========= */

    private static String normalizeLine(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFC)
                .replace('\u2013','-').replace('\u2014','-').replace('\u2212','-');
        return n.trim().replaceAll("\\s+", " ");
    }

    /** Ключ для индекса/поиска: нижний регистр, ё→е, одиночные пробелы. */
    public static String normalizeForIndex(String fullNameRaw) {
        return normWord(fullNameRaw).replaceAll("\\s+", " ").trim();
    }

    private static String normWord(String w) {
        return w == null ? "" :
                w.toLowerCase(Locale.forLanguageTag("ru"))
                        .replace('ё','е')
                        .trim();
    }

    private static boolean isTitleCase(String raw) {
        if (raw == null || raw.isEmpty()) return false;
        char c0 = raw.charAt(0);
        return Character.isLetter(c0) && Character.isUpperCase(c0);
    }

    private static String prettify(String raw) {
        if (raw == null || raw.isBlank()) return raw;
        String lower = raw.toLowerCase(Locale.forLanguageTag("ru"));
        String[] parts = lower.split("-");
        for (int i=0;i<parts.length;i++) {
            if (parts[i].isEmpty()) continue;
            parts[i] = Character.toUpperCase(parts[i].charAt(0)) + parts[i].substring(1);
        }
        return String.join("-", parts);
    }

    private static String joinNonEmpty(String sep, String... xs) {
        StringBuilder sb = new StringBuilder();
        for (String x : xs) {
            if (x == null || x.isBlank()) continue;
            if (!sb.isEmpty()) sb.append(sep);
            sb.append(x);
        }
        return sb.toString();
    }

    /* ========= Шумовые токены (нормализованные) =========
       Расширяйте под ваши данные; список безопасен для ФИО. */
    private static final Set<String> NOISE = Set.of(
            // формы собственности / типы
            "ооо","ип","зао","оао","пао","ао","гуп","муп","ано","аноу","гбу","гбуз","гбоу","гку","гау",
            "мбу","мбоу","мбдоу","мадоу","маоу","мкоу","мку","мау","мкук","мбук","фгбу","фгбуз","фгбоу","огбу","огбуз",

            // орг-слова
            "организация","учреждение","предприятие","компания","объединение","ассоциация","агентство","служба",
            "инспекция","институт","центр","управление","отдел","комитет","департамент","министерство","палата",
            "бюро","администрация","представительство","филиал","территориальный","территориальное","региональный",
            "государственное","бюджетное","казенное","автономное","некоммерческое","профессиональное","дополнительное",

            // территория/власть
            "республика","край","область","район","района","округ","округа","муниципальное","муниципального",
            "город","города","городской","городского","город-курорт","поселение","поселок","поселка","сельский",
            "сельского","сельсовет","станица","хутор","г","р-н","рн","мо","мр",

            // образование/дети
            "образование","образовательное","общеобразовательное","дошкольное","дошкольного","детский","сад","гимназия",
            "лицей","школа","средняя","колледж","техникум","университет","академия","кафедра","факультет",
            "учебный","учебно-методический","педагогический","развития","ребенка",

            // здравоохранение/соцзащита
            "здравоохранение","больница","клиника","клиническая","поликлиника","амбулатория","фап","санаторий",
            "диспансер","перинатальный","роддом","стационар","интернат","дом-интернат","пансионат",
            "социального","обслуживания","населения","приют","психоневрологический","гериатрический",

            // культура/спорт
            "культура","культуры","дом","дом культуры","дк","сдк","клуб","музей","историко-художественный",
            "библиотека","библиотечная","досуг","спорт","спортивная","дюсш","фок","стадион","дворец",

            // финансы/казна
            "финансы","финансов","казначейство","казначейства","налоговая","фнс","пфр","фсс","казна",

            // адресные и служебные
            "ул","улица","пр","просп","проспект","бул","бульвар","шоссе","тракт","пер","переулок",
            "проезд","квартал","микрорайон","мкр","кв","снт","тсж","жск","тсн","пгт",
            "имени","им","№","номер","именем",

            // общие кусочки из длинных названий
            "комплексный","комбинированного","общеразвивающего","вида",
            "для","детей","подростков","граждан","престарелых","инвалидов","несовершеннолетних"
    );


    private static boolean isNoise(String w) {
        return NOISE.contains(w);
    }

    /* ========= Пример локального запуска ========= */
    public static void main(String[] args) {
        Set<String> ln = Set.of("иванов","петров","сидоров","салтыкова-щедрина","де-вриз");
        Set<String> fn = Set.of("петр","пётр","иван","сергей","андрей","мария","анна","екатерина","ольга");

        LocalNameExtractor extractor = new LocalNameExtractor(new SimpleLexicon(ln, fn));

        List<String> samples = List.of(
                "Иванов Петр Сергеевич",
                "ООО Ромашка Иванов Петр",
                "петр   иванов",
                "Иванов П.С.",
                "Салтыкова-Щедрина анна евгенЬевна",
                "де-Вриз  Олег",
                "ГБУ \"Центр развития ребенка - Детский сад № 134\" Иванов Петр"
        );

        for (String s : samples) {
            Result r = extractor.extract(s);
            System.out.println(s + "  ->  " + (r == null ? "null" : r));
        }
    }
}
