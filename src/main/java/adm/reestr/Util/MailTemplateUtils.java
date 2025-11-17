package adm.reestr.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class MailTemplateUtils {

    /** Фиксированный список служебных плейсхолдеров — прямо в виде ${name}. */
    private static final List<String> SERVICE_TOKENS = new ArrayList<>(List.of(
            "${diploma}"
            // добавляйте сюда: "${unsubscribe}", "${serviceToken}", "${test1}", "${test2}", ...
    ));

    /** Достаём имя из токена вида ${ name } -> "name". */
    private static String extractNameFromToken(String token) {
        if (token == null) return null;
        Matcher m = Pattern.compile("\\$\\{\\s*([^}]+?)\\s*\\}").matcher(token);
        if (m.matches()) return m.group(1).trim();
        // если пришло без ${}, пытаемся «очистить»
        return token.replaceAll("[\\$\\{\\}\\s]", "");
    }

    /** Имена служебных плейсхолдеров без ${}, для построения регэкспов. */
    private static List<String> serviceNames() {
        return SERVICE_TOKENS.stream()
                .map(MailTemplateUtils::extractNameFromToken)
                .filter(Objects::nonNull)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());
    }

    private static String altNamesQuoted() {
        return serviceNames().stream()
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
    }

    // ${service}
    private static Pattern buildServicePlaceholder() {
        String alt = altNamesQuoted();
        return Pattern.compile("\\$\\{\\s*(?:" + alt + ")\\s*\\}", Pattern.CASE_INSENSITIVE);
    }

    // <p|div|span|li>…${service}…</…> — вырезаем целиком блок
    private static Pattern buildBlockWithService() {
        String alt = altNamesQuoted();
        return Pattern.compile(
                "<(p|div|span|li)(\\s+[^>]*)?>[^<>]*\\$\\{\\s*(?:" + alt + ")\\s*\\}[^<>]*</\\1>",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL
        );
    }

    private static final Pattern SERVICE_PLACEHOLDER = buildServicePlaceholder();
    private static final Pattern SERVICE_BLOCK       = buildBlockWithService();
    private static final Pattern EMPTY_TAG           = Pattern.compile(
            "<(p|div|span|li)(\\s+[^>]*)?>\\s*(?:&nbsp;)?\\s*</\\1>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );
    private static final Pattern ANY_PLACEHOLDER     = Pattern.compile("\\$\\{[^}]+\\}");

    /** Удаляет служебные плейсхолдеры и пустые контейнеры. */
    public static String stripServicePlaceholders(String s) {
        if (s == null) return null;
        String out = s;

        // 1) вырезаем простые блоки, содержащие служебный плейсхолдер
        out = SERVICE_BLOCK.matcher(out).replaceAll("");

        // 2) удаляем сами служебные ${...} в прочих местах
        out = SERVICE_PLACEHOLDER.matcher(out).replaceAll("");

        // 3) подчистить пустые p/div/span/li
        for (int i = 0; i < 3; i++) {
            String cleaned = EMPTY_TAG.matcher(out).replaceAll("");
            if (cleaned.equals(out)) break;
            out = cleaned;
        }
        return out.trim();
    }

    /** Проверка, остались ли НЕслужебные плейсхолдеры после рендера/очистки. */
    public static boolean hasUnresolvedNonServicePlaceholders(String s) {
        if (s == null || s.isBlank()) return false;
        return ANY_PLACEHOLDER.matcher(s).find(); // служебные к этому моменту уже вырезаны
    }
}
