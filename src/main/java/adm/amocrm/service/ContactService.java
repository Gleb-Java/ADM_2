package adm.amocrm.service;

import adm.amocrm.dto.CustomField;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ContactService {

    private final AmoValueNormalizer amoValueNormalizer;

    public ContactService(AmoValueNormalizer amoValueNormalizer) {
        this.amoValueNormalizer = amoValueNormalizer;
    }

    /**
     * Собрать payload для СОЗДАНИЯ контакта в amoCRM из строки Excel.
     * Теги берём из колонки, чьё название начинается с '#'.
     */
    public Map<String,Object> buildContactCreate(
            String fullName,
            Map<String, String> row,
            Map<String, CustomField> contactFieldIdsAndTypes
    ) {
        List<Map<String, Object>> cfields = new ArrayList<>();

        for (Map.Entry<String, CustomField> entry : contactFieldIdsAndTypes.entrySet()) {
            String colName = entry.getKey();
            if (colName != null && colName.stripLeading().startsWith("#")) continue;

            CustomField cf = entry.getValue();
            String raw = row.getOrDefault(colName, "");
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) continue;

            String type = cf.getType() == null ? "" : cf.getType().toLowerCase(Locale.ROOT);

            // --- ветка choice-полей ---
            if ("select".equals(type) || "radiobutton".equals(type) || "multiselect".equals(type)) {
                Object norm = amoValueNormalizer.normalize(value, type, cf.getValues()); // <— передаём карту вариантов

                if (norm == null) continue;

                List<Map<String,Object>> valuesArr;
                if ("multiselect".equals(type)) {
                    @SuppressWarnings("unchecked")
                    List<Long> ids = (List<Long>) norm;
                    if (ids == null || ids.isEmpty()) continue;
                    valuesArr = ids.stream()
                            .map(id -> Map.<String,Object>of("enum_id", id))
                            .toList();
                } else {
                    Long id = (Long) norm;
                    if (id == null) continue;
                    valuesArr = List.of(Map.of("enum_id", id));
                }

                cfields.add(Map.of(
                        "field_id", cf.getId(),
                        "values", valuesArr
                ));
                continue;
            }

            // --- обычные типы (date/number/text/...) ---
            Object normalized = ("date".equals(type) || "date_time".equals(type) || "birthday".equals(type)
                    || "number".equals(type) || "numeric".equals(type))
                    ? amoValueNormalizer.normalize(value, type,null)
                    : value;

            if (normalized == null) continue;

            cfields.add(Map.of(
                    "field_id", cf.getId(),
                    "values", List.of(Map.of("value", normalized))
            ));
        }

        Map<String, Object> contact = new LinkedHashMap<>();
        contact.put("first_name", fullName);

        // теги из специальных колонок, если нужны
        List<String> tags = extractTagsFromRow(row);
        if (!tags.isEmpty()) {
            List<Map<String,Object>> tagObjs = tags.stream()
                    .filter(t -> t != null && !t.isBlank())
                    .map(String::trim).distinct()
                    .map(t -> Map.<String,Object>of("name", t))
                    .toList();
            if (!tagObjs.isEmpty()) {
                contact.put("_embedded", Map.of("tags", tagObjs));
            }
        }

        if (!cfields.isEmpty()) {
            contact.put("custom_fields_values", cfields);
        }
        return contact;
    }

    /**
     * Payload для ОБНОВЛЕНИЯ контакта (PATCH /api/v4/contacts).
     * Добавляем "id" к тому же payload’у, что и на create.
     */
    public Map<String,Object> buildContactUpdate(
            Long contactId,
            String fullName,
            Map<String, String> row,
            Map<String, CustomField> contactFieldIdsAndTypes
    ) {
        Map<String,Object> contact = buildContactCreate(fullName, row, contactFieldIdsAndTypes);
        contact.put("id", contactId);
        return contact;
    }

    /**
     * Найти первую колонку, чьё имя начинается с '#', распарсить значения
     * (в ячейке может быть несколько через запятую), вернуть уникальный список.
     * Пример: "#Теги" -> "VIP, Новый" => ["VIP","Новый"]
     */
    private List<String> extractTagsFromRow(Map<String, String> row) {
        if (row == null || row.isEmpty()) return List.of();

        // 1) ищем ключ с ведущим '#'
        String hashKey = null;
        for (String key : row.keySet()) {
            if (key != null && key.stripLeading().startsWith("#")) {
                hashKey = key;
                break; // по условию у тебя максимум одна такая колонка
            }
        }
        if (hashKey == null) return List.of();

        // 2) читаем значение и разбиваем по запятой
        String cell = row.get(hashKey);
        if (cell == null || cell.isBlank()) return List.of();

        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String part : cell.split(",")) {
            String v = part.trim();
            if (!v.isEmpty()) unique.add(v);
        }
        return new ArrayList<>(unique);
    }
}