package adm.amocrm.service;

import adm.amocrm.dto.CustomField;
import adm.amocrm.dto.TokenResponse;
import adm.amocrm.store.TokenStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Универсальный сервис для работы с кастомными полями в amoCRM
 * Поддерживает контакты (contacts), сделки (leads), компании (companies)
 */
@Service
public class CustomFieldService {

    private static final Logger logger = LoggerFactory.getLogger(CustomFieldService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final TokenStore tokenStore;


    @Value("${amocrm.base-url}")
    private String baseUrl;

    public CustomFieldService(RestTemplate restTemplate,
                              ObjectMapper objectMapper,
                              TokenStore tokenStore) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.tokenStore = tokenStore;
    }

    /**
     * Получить все кастомные поля для сущности amoCRM (contacts, leads, companies)
     * @param entity "contacts", "leads" или "companies"
     */
    public List<CustomField> customFields(String entity) {
        String url = baseUrl + "/api/v4/" + entity + "/custom_fields";

        HttpHeaders headers = authHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        HttpEntity<Void> req = new HttpEntity<>(headers);

        ResponseEntity<String> resp;
        try {
            resp = restTemplate.exchange(url, HttpMethod.GET, req, String.class);
        } catch (RestClientException ex) {
            logger.error("Error fetching custom fields for {}: {}", entity, ex.getMessage());
            return Collections.emptyList();
        }
        if (!resp.getStatusCode().is2xxSuccessful()) {
            logger.error("Failed to fetch custom fields for {}: {}", entity, resp.getStatusCode());
            return Collections.emptyList();
        }

        try {
            JsonNode root = objectMapper.readTree(resp.getBody());
            JsonNode arr  = root.path("_embedded").path("custom_fields");
            if (!arr.isArray()) return Collections.emptyList();

            List<CustomField> list = new ArrayList<>();
            for (JsonNode f : arr) {
                long   id   = f.path("id").asLong();
                String name = f.path("name").asText(null);
                String type = f.path("type").asText(null);
                Map<String, String> valuesMap = Collections.emptyMap();
                if (isChoiceType(type)) {
                    valuesMap = extractEnumsAsMap(f); // имя варианта -> enum_id (строкой)
                }
                list.add(new CustomField(id, name, type, valuesMap));
            }

            if (logger.isDebugEnabled()) {
                logger.debug("Loaded {} custom fields for {}: {}", list.size(), entity, list);
            }
            return list;

        } catch (Exception e) {
            logger.error("Error parsing custom fields response for {}", entity, e);
            return Collections.emptyList();
        }
    }

    private boolean isChoiceType(String type) {
        if (type == null) return false;
        String t = type.toLowerCase(Locale.ROOT);
        return t.equals("select") || t.equals("multiselect") || t.equals("radiobutton") || t.equals("category");
    }

    /**
     * Достаёт варианты поля (enums) из двух возможных схем ответа:
     * 1) "enums": [ { "id": 123, "value": "Вариант" }, ... ]
     * 2) "_embedded": { "enums": [ {...} ] }
     * Возвращает Map<displayName, enumIdAsString>
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> extractEnumsAsMap(JsonNode fieldNode) {
        JsonNode enums = fieldNode.path("enums");
        if (!enums.isArray() || enums.isEmpty()) {
            enums = fieldNode.path("_embedded").path("enums");
        }
        if (!enums.isArray() || enums.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, String> map = new LinkedHashMap<>();
        for (JsonNode e : enums) {
            String idStr = e.path("id").isNumber()
                    ? String.valueOf(e.path("id").asLong())
                    : e.path("id").asText(null);
            String label = e.path("value").asText(null);
            if (idStr != null && label != null) {
                map.put(label, idStr);
            }
        }
        return map;
    }

    /**
     * Создать кастомное поле для сущности amoCRM.
     * В amoCRM v4 создание — МАССИВ объектов, даже один: [{...}]
     * @param entity "contacts", "leads" или "companies"
     * @param name внутреннее имя (отображаемое) поля
     * @param type "text", "numeric", "date", "date_time", "select", "multiselect", ...
     * @return id созданного поля
     */
    public Long createCustomField(String entity, String name, String type) throws JsonProcessingException {
        String url = baseUrl + "/api/v4/" + entity + "/custom_fields";

        Map<String, Object> field = new LinkedHashMap<>();
        field.put("name", name);
        field.put("type", type);
        // при необходимости можно добавить settings/enums

        String json = objectMapper.writeValueAsString(List.of(field)); // <— массив!

        HttpHeaders headers = authHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        HttpEntity<String> req = new HttpEntity<>(json, headers);

        ResponseEntity<String> resp;
        try {
            resp = restTemplate.exchange(url, HttpMethod.POST, req, String.class);
        } catch (RestClientException ex) {
            throw new RuntimeException("Error creating custom field", ex);
        }
        if (!resp.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException(
                    String.format("Failed to create custom field '%s' for %s: %s (%s)",
                            name, entity, resp.getStatusCode(), resp.getBody()));
        }

        String body = resp.getBody();
        try {
            JsonNode root = objectMapper.readTree(body);

            // Чаще всего ответ приходит в _embedded.custom_fields[0].id
            JsonNode embedded = root.path("_embedded").path("custom_fields");
            if (embedded.isArray() && !embedded.isEmpty() && embedded.get(0).has("id")) {
                long id = embedded.get(0).get("id").asLong();
                logger.info("Created custom field '{}' for {} with id={}", name, entity, id);
                return id;
            }

            // Иногда (редко) возвращают прямо объект
            if (root.has("id")) {
                long id = root.get("id").asLong();
                logger.info("Created custom field '{}' for {} with id={}", name, entity, id);
                return id;
            }

            logger.error("Unexpected createField response format for {}: {}", entity, body);
            throw new RuntimeException("Unexpected response format when creating custom field");

        } catch (Exception e) {
            logger.error("Error parsing create field response for {}: {}", entity, body, e);
            throw new RuntimeException("Error parsing response for createCustomField", e);
        }
    }

    /**
     * Проверяет существование указанных полей (по ИМЕНИ), создаёт отсутствующие, возвращает карту имя->id.
     * Имя сравниваем без учёта регистра и лишних пробелов, чтобы не ломаться на дубликатах.
     */
    public Map<String, CustomField> ensureCustomFields(String entity, List<String> names) {
        List<CustomField> existing = customFields(entity);

        System.out.println("=== Существующие поля (" + entity + ") ===");
        existing.forEach(f ->
                System.out.println("  name=" + f.getName() + ", id=" + f.getId() + ", type=" + f.getType()));
        System.out.println("=========================================");

        Map<String, CustomField> byNormName = new LinkedHashMap<>();
        for (CustomField f : existing) {
            String key = norm(f.getName());
            if (byNormName.containsKey(key)) {
                CustomField prev = byNormName.get(key);
                logger.warn("Duplicate custom field name '{}' (ids: {} / {}), keep the first",
                        f.getName(), prev.getId(), f.getId());
                continue;
            }
            byNormName.put(key, f);
        }

        Map<String, CustomField> result = new LinkedHashMap<>();

        for (String name : names) {
            String key = norm(name);
            if (byNormName.containsKey(key)) {
                CustomField cf = byNormName.get(key);
                result.put(name, cf);
                System.out.println("[USE] Существующее поле: " + name + " => id=" + cf.getId() + ", type=" + cf.getType());
            } else {
                try {
                    String type = "text";
                    Long id = createCustomField(entity, name, type);
                    CustomField cf = new CustomField(id, name, type);
                    result.put(name, cf);
                    System.out.println("[CREATE] Создано поле: " + name + " => id=" + id + ", type=" + type);
                } catch (Exception e) {
                    System.err.println("[ERROR] Не удалось создать поле: " + name + " — " + e.getMessage());
                }
            }
        }

        if (logger.isDebugEnabled()) {
            logger.debug("ensureCustomFields({}) -> {}", entity, result);
        }
        return result;
    }

    /** Приводим имя к нормализованному виду: trim + lowerCase */
    private String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Формирует заголовки с токеном
     */
    private HttpHeaders authHeaders() {
        TokenResponse token = tokenStore.get("default");
        if (token == null) throw new RuntimeException("Token not found");
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token.getAccessToken());
        return headers;
    }
}