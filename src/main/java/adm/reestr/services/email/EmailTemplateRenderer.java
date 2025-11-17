package adm.reestr.services.email;

import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;
import org.springframework.util.PropertyPlaceholderHelper;
import org.springframework.web.util.HtmlUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EmailTemplateRenderer {

    private static final Pattern PLACEHOLDER =
            Pattern.compile("\\$\\{([\\p{L}_][\\p{L}\\p{N}_-]*(?:\\.[\\p{L}_][\\p{L}\\p{N}_-]*)*)(?::[^}]*)?}");

    private final PropertyPlaceholderHelper helper =
            new PropertyPlaceholderHelper("${", "}", ":", true);

    private final ExpressionParser parser = new SpelExpressionParser();

    public List<String> extractVariables(String text) {
        if (text == null || text.isEmpty()) return List.of();
        LinkedHashSet<String> vars = new LinkedHashSet<>();
        Matcher m = PLACEHOLDER.matcher(text);
        while (m.find()) vars.add(m.group(1));
        return new ArrayList<>(vars);
    }

    /**
     * Надёжный render: сначала берём "root" из model по первой части до точки,
     * затем парсим оставшуюся часть SpEL-выражения относительно найденного объекта.
     */
    public String renderString(String template, Map<String, ?> model, boolean htmlEscapeValues) {
        if (template == null) return null;

        // безопасно копируем model в Map<String,Object>
        Map<String, Object> variables = new HashMap<>();
        if (model != null) variables.putAll(model);

        // EvaluationContext — будем использовать для вычисления выражений относительно базовых объектов
        StandardEvaluationContext evalCtx = new StandardEvaluationContext();
        // не обязательно setVariables — мы будем передавать root-объект при getValue(..., root)
        // но добавим переменные как вспомогательные, на всякий случай
        evalCtx.setVariables(variables);

        return helper.replacePlaceholders(template, placeholderName -> {
            Object value = null;

            try {
                // Если плейсхолдер содержит точку — разбиваем: rootKey + restExpr
                int dot = placeholderName.indexOf('.');
                if (dot >= 0) {
                    String rootKey = placeholderName.substring(0, dot);
                    String restExpr = placeholderName.substring(dot + 1);

                    // попробуем найти базовый объект в model
                    Object base = variables.get(rootKey);

                    if (base != null) {
                        // вычисляем restExpr относительно base (геттеры/поля/индексы будут работать)
                        value = parser.parseExpression(restExpr).getValue(evalCtx, base);
                    } else {
                        // если base не найден — попробуем трюк: если rootKey == "rootVariable" ... (fallback)
                        // пробуем вычислить выражение как обычный SpEL (на случай, если имя - глобальная переменная)
                        try {
                            value = parser.parseExpression(placeholderName).getValue(evalCtx);
                        } catch (Exception ex) {
                            value = null;
                        }
                    }
                } else {
                    // без точки: сначала проверим прямое наличие в верхнем уровне model
                    if (variables.containsKey(placeholderName)) {
                        value = variables.get(placeholderName);
                    } else {
                        // иначе дадим шанс SpEL (например, это выражение вроде "contract.course.courseName")
                        try {
                            value = parser.parseExpression(placeholderName).getValue(evalCtx);
                        } catch (Exception ex) {
                            value = null;
                        }
                    }
                }
            } catch (Exception ex) {
                value = null;
            }

            // DEBUG (оставь временно, потом можно удалить)
            System.out.println("Placeholder: " + placeholderName + ", value: " + value);

            if (value == null) return null; // PropertyPlaceholderHelper применит :default если он есть
            String s = Objects.toString(value, "");
            return htmlEscapeValues ? HtmlUtils.htmlEscape(s) : s;
        });
    }
}


