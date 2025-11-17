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
public class LeadService {

    private final AmoValueNormalizer amoValueNormalizer;

    public LeadService(AmoValueNormalizer amoValueNormalizer) {
        this.amoValueNormalizer = amoValueNormalizer;
    }

    /** Создание лида (POST /api/v4/leads[..]) */
    public Map<String,Object> buildLeadCreate(String name,
                                              Map<String, String> row,
                                              Map<String, CustomField> leadFieldIdsAndTypes,
                                              Long pipelineId,
                                              Long responsibleUserId,
                                              Long contactIdByName) {

        List<Map<String, Object>> lfields = new ArrayList<>();

        for (Map.Entry<String, CustomField> entry : leadFieldIdsAndTypes.entrySet()) {
            String colName = entry.getKey();

            // исключаем только колонки, которые НАЧИНАЮТСЯ с '#'
            if (colName != null && colName.stripLeading().startsWith("#")) {
                continue;
            }

            CustomField cf = entry.getValue();
            String raw   = row.getOrDefault(colName, "");
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) continue;

            String type = cf.getType() == null ? "" : cf.getType().toLowerCase(Locale.ROOT);

            // ====== СПИСОЧНЫЕ ТИПЫ → enum_id ======
            if ("select".equals(type) || "radiobutton".equals(type) || "multiselect".equals(type)) {
                Object norm = amoValueNormalizer.normalize(value, type, cf.getValues()); // ← передаём карту вариантов
                if (norm == null) continue;

                if ("multiselect".equals(type)) {
                    @SuppressWarnings("unchecked")
                    List<Long> ids = (List<Long>) norm;
                    if (ids == null || ids.isEmpty()) continue;

                    List<Map<String,Object>> valuesArr = ids.stream()
                            .map(id -> Map.<String,Object>of("enum_id", id))
                            .toList();

                    lfields.add(Map.of(
                            "field_id", cf.getId(),
                            "values", valuesArr
                    ));
                } else {
                    Long enumId = (Long) norm;
                    if (enumId == null) continue;

                    lfields.add(Map.of(
                            "field_id", cf.getId(),
                            "values", List.of(Map.of("enum_id", enumId))
                    ));
                }
                continue;
            }

            // ====== ПРОЧИЕ ТИПЫ (date/date_time/number/text/...) ======
            Object normalized = ("date".equals(type) || "date_time".equals(type) || "birthday".equals(type)
                    || "number".equals(type) || "numeric".equals(type))
                    ? amoValueNormalizer.normalize(value, type,null)
                    : value;

            if (normalized == null) continue;

            lfields.add(Map.of(
                    "field_id", cf.getId(),
                    "values",   List.of(Map.of("value", normalized))
            ));
        }

        Map<String, Object> lead = new LinkedHashMap<>();
        lead.put("name",        name);
        lead.put("pipeline_id", pipelineId);
        if (pipelineId == null){
            lead.remove("pipeline_id");
        }

        if (responsibleUserId != null) { // ← вот тут ставим ответственного
            lead.put("responsible_user_id", responsibleUserId);
        }

        if (!lfields.isEmpty()) {
            lead.put("custom_fields_values", lfields);
        }
        Map<String, Object> embedded = new LinkedHashMap<>();

        if (contactIdByName != null) {
            embedded.put("contacts", List.of(Map.of("id", contactIdByName)));
        }

        List<String> tags = extractTagsFromRow(row);
        if (!tags.isEmpty()) {
            List<Map<String,Object>> tagObjs = tags.stream()
                    .filter(t -> t != null && !t.isBlank())
                    .map(String::trim)
                    .distinct()
                    .map(t -> Map.<String,Object>of("name", t))
                    .toList();
            embedded.put("tags", tagObjs);
        }

        if (!embedded.isEmpty()) {
            lead.put("_embedded", embedded);
        }
        // при желании можно добавить: status_id, price, responsible_user_id, created_at и т.д.
        return lead;
    }

    /** Обновление лида (PATCH /api/v4/leads[..]) */
    public Map<String,Object> buildLeadUpdate(Long leadId,
                                              String name,
                                              Map<String,String> row,
                                              Map<String, CustomField> leadFieldIdsAndTypes,
                                              Long pipelineId,
                                              Long responsibleUserId,
                                              Long contactIdByName,
                                              Long statusId) {
        Map<String,Object> lead = buildLeadCreate(name, row, leadFieldIdsAndTypes, pipelineId, responsibleUserId, contactIdByName);
        // на PATCH обычно pipeline_id не передают, если не переносишь воронку
        lead.put("id", leadId);
        if (pipelineId == null) {
            // не переносим — не трогаем воронку/статус
            lead.remove("pipeline_id");
            lead.remove("status_id");
        } else {
            // переносим — оставляем pipeline_id
            if (statusId != null) {
                lead.put("status_id", statusId);
            }
        }
        return lead;
    }

    /** Ищем первую колонку, начинающуюся с '#', разбиваем по запятой, чистим и убираем дубли */
    private List<String> extractTagsFromRow(Map<String, String> row) {
        if (row == null || row.isEmpty()) return List.of();

        String hashKey = null;
        for (String key : row.keySet()) {
            if (key != null && key.stripLeading().startsWith("#")) {
                hashKey = key;
                break; // максимум одна такая колонка
            }
        }
        if (hashKey == null) return List.of();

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