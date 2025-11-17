package adm.amocrm.controller;

import adm.amocrm.dto.CustomField;
import adm.amocrm.dto.TokenResponse;
import adm.amocrm.service.ContactService;
import adm.amocrm.service.ContractSyncService;
import adm.amocrm.service.CustomFieldService;
import adm.amocrm.service.ExcelParsService;
import adm.amocrm.service.ImportProgressService;
import adm.amocrm.service.LeadService;
import adm.amocrm.service.LeadSyncService;
import adm.amocrm.store.TokenStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Контроллер импорта: читает Excel, строит сложный payload для amoCRM v4 API complex leads
 * и отправляет запросы на создание сделок вместе с контактами.
 */
@RestController
@RequiredArgsConstructor
public class ImportController {

    private static final int BATCH_SIZE = 50;
    private static final Logger logger = LoggerFactory.getLogger(ImportController.class);

    private final TokenStore tokenStore;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final CustomFieldService customFieldService;
    private final LeadSyncService leadSyncService;
    private final LeadService leadService;
    private final ContactService contactService;
    private final ImportProgressService progressService;
    private final ExcelParsService excelParsService;
    private final ContractSyncService contractSyncService;

    // не final, чтобы не попадало в сгенерённый конструктор
    @Value("${amocrm.base-url}")
    private String baseUrl;

    @PostConstruct
    void setUp() {
        // переносим сюда «особую» инициализацию
        this.objectMapper.getFactory().configure(
                com.fasterxml.jackson.core.JsonGenerator.Feature.ESCAPE_NON_ASCII, false
        );
    }

    @PostMapping(path = "/api/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> importData(
            @RequestParam("file") MultipartFile file,
            @RequestParam("leadColumns") String leadColumnsJson,
            @RequestParam("contactColumns") String contactColumnsJson,
            @RequestParam("primary_id") Long primary_id,
            @RequestParam("secondary_ids") List<Long> secondary_ids,
            @RequestParam(value = "sseId", required = false) String sseId,
            @RequestParam(value = "responsible_user_id", required = false) Long responsibleUserId,
            @RequestParam(value = "extra_option", required = false) Boolean extra_option,
            @RequestParam(value = "primary_status_id", required = false) Long primaryStatusId
            ) throws IOException {

        TokenResponse token = tokenStore.get("default");
        if (token == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token not found");
        }

        System.out.println(primary_id);
        System.out.println(primaryStatusId);
        progressService.progress(sseId, "🚀 Импорт запущен");
        progressService.progress(sseId, "Чтение параметров запроса...");

        // 1) Распаковываем JSON‑массив колонок
        final List<String> leadColumns = objectMapper.readValue(leadColumnsJson, new TypeReference<>() {});
        final List<String> contactColumns = objectMapper.readValue(contactColumnsJson, new TypeReference<>() {});
        progressService.progress(sseId, String.format(
                "Получены колонки: сделки=%d, контакты=%d", leadColumns.size(), contactColumns.size()
        ));

        progressService.progress(sseId, String.format(
                "ℹ Параметры: основная воронка=%d, доп=%s, ответственный=%s",
                primary_id,
                (secondary_ids == null || secondary_ids.isEmpty()) ? "—" : secondary_ids,
                responsibleUserId == null ? "—" : responsibleUserId
        ));

        // 2) Кастомные поля
        progressService.progress(sseId, "Проверка/создание кастомных полей...");
        List<String> filteredContactColumns = new ArrayList<>(contactColumns.stream()
                .filter(col -> col != null && !col.contains("#"))
                .toList());
        List<String> filteredLeadColumns = new ArrayList<>(leadColumns.stream()
                .filter(col -> col != null && !col.contains("#"))
                .toList());

        if (filteredContactColumns.contains("Номер заявки")){
            filteredContactColumns.add("Ссылка на Flow");
        }
        if (filteredLeadColumns.contains("Номер заявки")) {
            filteredLeadColumns.add("Ссылка на Flow");
        }
        final Map<String, CustomField> contactFieldIdsAndTypes =
                customFieldService.ensureCustomFields("contacts", filteredContactColumns);
        progressService.progress(sseId, "✅ Кастомные поля для контактов: " + contactFieldIdsAndTypes.size());

        final Map<String, CustomField> leadFieldIdsAndTypes =
                customFieldService.ensureCustomFields("leads", filteredLeadColumns);
        progressService.progress(sseId, "✅ Кастомные поля для сделок: " + leadFieldIdsAndTypes.size());

        progressService.progress(sseId, "Загрузка существующих данных из amoCRM...");
        final List<Map<String, Object>> pipelineLeadList = leadSyncService.fetchLeadsInPipeline(primary_id);
        final List<Map<String, Object>> contactList = contractSyncService.fetchAllContacts();


        List<Map<String, Object>> extraPipelineLeadList = new ArrayList<>();
        if (secondary_ids != null && !secondary_ids.isEmpty()) {
            for (Long secondaryId : secondary_ids) {
                List<Map<String, Object>> tempList = leadSyncService.fetchLeadsInPipeline(secondaryId);
                if (tempList != null && !tempList.isEmpty()) {
                    extraPipelineLeadList.addAll(tempList);
                }
            }
        }

        progressService.progress(sseId, String.format(
                "Найдено: лидов (осн.)=%d, лидов (доп.)=%d, всего=%d; контактов=%d",
                pipelineLeadList.size(),
                extraPipelineLeadList.size(),
                pipelineLeadList.size() + extraPipelineLeadList.size(),
                contactList.size()
        ));

        final Set<Long> extraLeadIds = extraPipelineLeadList.stream()
                .map(this::extractLeadIdSafely)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        final boolean moveFromSecondary = Boolean.TRUE.equals(extra_option);

        Long primaryNormalStatusId = null;
        if (moveFromSecondary) {
            primaryNormalStatusId = fetchFirstNormalStatusIdOfPipeline(primary_id, token.getAccessToken());
            progressService.progress(sseId, "Статус для переноса: " + String.valueOf(primaryNormalStatusId));
        }


        // Индексы для быстрых lookup’ов
        final Map<String, Map.Entry<Long, Long>> existingLeadByName = buildExistingIndex(pipelineLeadList);
        existingLeadByName.putAll(buildExistingIndex(extraPipelineLeadList));

        final Map<String, Long> existingContactByName = buildContactIndex(contactList);
        final Map<String, Long> existingContactByKey  = buildContactIndexByKey(contactList);


        progressService.progress(sseId, "Чтение Excel и подготовка строк...");

        // 4) Чтение Excel один раз
        progressService.progress(sseId, "Чтение Excel и подготовка строк...");
        final List<String> unionColumns = unionOrdered(contactColumns, leadColumns);
        final List<Map<String, String>> unifiedRows = excelParsService.parseExcelOnce(file, unionColumns);

        System.out.println(unifiedRows);
        if (leadColumns.contains("Номер заявки")){
            leadColumns.add("Ссылка на Flow");
        }
        if (contactColumns.contains("Номер заявки")){
            contactColumns.add("Ссылка на Flow");
        }
        System.out.println(leadColumns);



        List<Map<String, String>> contactRows = project(unifiedRows, contactColumns);
        List<Map<String, String>> leadRows    = project(unifiedRows, leadColumns);
        System.out.println(leadRows);

        if (contactRows.size() != leadRows.size()) {
            progressService.progress(sseId, "❌ Ошибка: Кол-во контактных и лидовых строк не совпадает");
            progressService.complete(sseId);
            throw new IllegalArgumentException("Кол-во контактных и лидовых строк не совпадает");
        }

        // 5) Подготовка операций
        final List<Map<String,Object>> contactUpdates = new ArrayList<>();
        final List<Map<String,Object>> leadUpdates    = new ArrayList<>();
        final List<Map<String,Object>> contactToCreate = new ArrayList<>();
        final List<Map<String,Object>> leadToCreate    = new ArrayList<>();
        final List<Map<String,Object>> toCreateComplex = new ArrayList<>();

        progressService.progress(sseId, "Сопоставление строк Excel с существующими данными...");


        System.out.println(existingLeadByName);

        int count = 0;
        for (int i = 0, n = leadRows.size(); i < n; i++) {
            final Map<String,String> contactRow = contactRows.get(i);
            final Map<String,String> leadRow    = leadRows.get(i);

            count++;
            if (count % 100 == 0) {
                progressService.progress(sseId, "Обработано строк: " + count);
            }

            final String last   = leadRow.getOrDefault("Фамилия", "").trim();
            final String first  = leadRow.getOrDefault("Имя", "").trim();
            final String middle = leadRow.getOrDefault("Отчество", "").trim();

            final String rawName = String.join(" ", last, first, middle);
            final String name = normalize(rawName);                 // «красивое» имя для записи в сущности
            final String contactKey = makeContactNameKey(last, first, middle); // ключ F/И/О в любом порядке

            // Сначала пытаемся обновить существующую сделку с привязанным контактом
            String lookupKey = normalize(rawName).toLowerCase(Locale.ROOT);
            var existing = existingLeadByName.get(lookupKey);


            if (existing != null) {
                final Long leadId    = existing.getKey();
                final Long contactId = existing.getValue();

                final Map<String,Object> contactUpd = contactService.buildContactUpdate(
                        contactId, name, contactRow, contactFieldIdsAndTypes
                );
                contactUpdates.add(contactUpd);

                // Если галочка включена И лид из доп. воронки — переносим его в основную
                final boolean shouldMoveToPrimary = moveFromSecondary && extraLeadIds.contains(leadId) && primaryNormalStatusId != null;

                final Long pipelineForUpdate = shouldMoveToPrimary ? primary_id : null;
                final Long statusForUpdate   = shouldMoveToPrimary ? primaryNormalStatusId : null;



                if (shouldMoveToPrimary) {
                    progressService.progress(sseId,
                            String.format("↪ Перенос сделки %d → pipeline %d, status %d",
                                    leadId, primary_id, statusForUpdate));
                }

                leadUpdates.add(leadService.buildLeadUpdate(
                        leadId, name, leadRow, leadFieldIdsAndTypes,
                        pipelineForUpdate, responsibleUserId, null,
                        statusForUpdate
                ));

            } else {
                // Сделки нет — смотрим контакты. Если контакт уже есть → создаём обычную сделку с привязкой.
                final Long existingContactId = existingContactByKey.get(contactKey);
                if (existingContactId != null) {
                    final Map<String,Object> leadCreate = leadService.buildLeadCreate(
                            name,
                            leadRow,
                            leadFieldIdsAndTypes,
                            primary_id,
                            responsibleUserId,
                            existingContactId   // привязываем существующий контакт
                    );
                    leadToCreate.add(leadCreate);
                } else {
                    // Нет ни сделки, ни контакта — создаём COMPLEX (с вложенным новым контактом)
                    final Map<String,Object> complex = buildComplexLead(
                            leadRow, leadFieldIdsAndTypes,
                            contactRow, contactFieldIdsAndTypes,
                            name, primary_id, responsibleUserId
                    );
                    toCreateComplex.add(complex);
                }
            }
        }

        planProgress(
                sseId,
                toCreateComplex.size(),
                leadToCreate.size(),
                contactUpdates.size(),
                leadUpdates.size()
        );

        progressService.progress(sseId, "Подготовка завершена: "
                + "к созданию: " + toCreateComplex.size()
                + ", к обновлению контактов: " + contactUpdates.size()
                + ", к обновлению сделок: " + leadUpdates.size());

        // 6) Отправка батчами — показываем секции ТОЛЬКО если списки не пустые
        final HttpHeaders headers = buildAuthJsonHeaders(token.getAccessToken());

        // Complex leads
        final int createdComplexBatches = runBatchesIfAny(
                sseId,
                toCreateComplex,
                baseUrl + "/api/v4/leads/complex",
                HttpMethod.POST,
                headers,
                "Создание новых сделок (complex)",
                "Creating leads batch",
                (batchIndex, totalBatches, batchSize) ->
                        progressService.progress(sseId,
                                String.format("Создание complex: %d/%d батчей (элементов: %d)",
                                        batchIndex, totalBatches, batchSize))
        );

        // Обычные сделки с привязкой контактов
        final int createdPlainBatches = runBatchesIfAny(
                sseId,
                leadToCreate,
                baseUrl + "/api/v4/leads",
                HttpMethod.POST,
                headers,
                "Создание обычных сделок (с привязкой контактов)",
                "Creating plain leads batch",
                (batchIndex, totalBatches, batchSize) ->
                        progressService.progress(sseId,
                                String.format("Создание сделок: %d/%d батчей (элементов: %d)",
                                        batchIndex, totalBatches, batchSize))
        );

        // Обновление контактов
        final int contactBatches = runBatchesIfAny(
                sseId,
                contactUpdates,
                baseUrl + "/api/v4/contacts",
                HttpMethod.PATCH,
                headers,
                "Обновление контактов",
                "Batch contacts update",
                (batchIndex, totalBatches, batchSize) ->
                        progressService.progress(sseId,
                                String.format("Обновление контактов: %d/%d батчей (элементов: %d)",
                                        batchIndex, totalBatches, batchSize))
        );

        // Обновление сделок
        final int leadBatches = runBatchesIfAny(
                sseId,
                leadUpdates,
                baseUrl + "/api/v4/leads",
                HttpMethod.PATCH,
                headers,
                "Обновление сделок",
                "Batch leads update",
                (batchIndex, totalBatches, batchSize) ->
                        progressService.progress(sseId,
                                String.format("Обновление сделок: %d/%d батчей (элементов: %d)",
                                        batchIndex, totalBatches, batchSize))
        );

        // Итог
        String summary = String.format(
                "✅ Импорт завершён: обработано %d строк; " +
                        "создано complex: %d (батчей %d); создано обычных: %d (батчей %d); " +
                        "обновлено контактов: %d (батчей %d); обновлено сделок: %d (батчей %d)",
                count,
                toCreateComplex.size(), createdComplexBatches,
                leadToCreate.size(),    createdPlainBatches,
                contactUpdates.size(),  contactBatches,
                leadUpdates.size(),     leadBatches
        );
        progressService.progress(sseId, summary);
        progressService.complete(sseId);

        return ResponseEntity.ok(summary);
    }

    @GetMapping(path = "/api/import/stream")
    public SseEmitter stream(@RequestParam String sseId) {
        return progressService.subscribe(sseId);
    }

    private HttpHeaders buildAuthJsonHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @FunctionalInterface
    interface BatchProgress {
        // batchIndex — № батча начиная с 1, totalBatches — всего батчей, batchSize — элементов в текущем батче
        void onBatch(int batchIndex, int totalBatches, int batchSize);
    }

    private void planProgress(String sseId,
                              int complexCreates, int plainCreates,
                              int contactUpdates, int leadUpdates) {
        progressService.progress(
                sseId,
                String.format("📊 План: создать complex=%d, обычных=%d; обновить контактов=%d, сделок=%d",
                        complexCreates, plainCreates, contactUpdates, leadUpdates)
        );
    }

    private int sendBatches(
            List<Map<String, Object>> items,
            String url,
            HttpMethod method,
            HttpHeaders headers,
            String logPrefix,
            BatchProgress progress // новый параметр
    ) throws JsonProcessingException {

        int totalBatches = (items.isEmpty() ? 0 : ((items.size() - 1) / BATCH_SIZE) + 1);
        int batchNum = 0;

        for (int i = 0, n = items.size(); i < n; i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, n);
            List<Map<String, Object>> batch = items.subList(i, end);
            String body = objectMapper.writeValueAsString(batch);

            batchNum++;
            if (progress != null) progress.onBatch(batchNum, totalBatches, batch.size());

            HttpEntity<String> entity = new HttpEntity<>(body, headers);
            try {
                ResponseEntity<String> resp = restTemplate.exchange(url, method, entity, String.class);
                logger.info("{} {} response: {} {}", logPrefix, batchNum, resp.getStatusCode(), resp.getBody());
            } catch (RestClientException ex) {
                logger.error("Error in {} {}: {}", logPrefix, batchNum, ex.getMessage(), ex);
                // Можно также слать ошибку в SSE:
                // progressService.progress(sseId, "❗ Ошибка в " + logPrefix + " " + batchNum + ": " + ex.getMessage());
            }
        }
        return batchNum;
    }

    private Long fetchFirstNormalStatusIdOfPipeline(long pipelineId, String accessToken) {
        // Можно дернуть конкретно статусы воронки:
        // String url = String.format("%s/api/v4/leads/pipelines/%d/statuses", baseUrl, pipelineId);

        // Либо общую ручку с with=stages (как в AmoCrmController) и отфильтровать нужную
        String url = String.format("%s/api/v4/leads/pipelines?with=stages", baseUrl);

        HttpHeaders headers = buildAuthJsonHeaders(accessToken); // у тебя уже есть подобный метод
        HttpEntity<Void> req = new HttpEntity<>(headers);

        ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, req, String.class);
        String body = resp.getBody();
        if (body == null || body.isBlank()) return null;

        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode pipelines = root.path("_embedded").path("pipelines");
            if (!pipelines.isArray()) return null;

            for (JsonNode pipe : pipelines) {
                if (pipe.path("id").asLong() != pipelineId) continue;

                JsonNode statuses = pipe.path("_embedded").path("statuses");
                if (!statuses.isArray()) return null;

                for (JsonNode st : statuses) {
                    long sid = st.path("id").asLong();
                    String name = st.path("name").asText("").toLowerCase(Locale.ROOT);

                    // исключаем «Неразобранное» и финальные
                    if (sid == 142L || sid == 143L) continue;
                    if (name.contains("нера") || name.contains("unsorted")) continue;

                    return sid; // первый подходящий — и есть "первичный контакт" и т.п.
                }
            }
        } catch (Exception e) {
            // можно залогировать, но не падать
            progressService.progress(null, "⚠ Не удалось разобрать статусы воронки: " + e.getMessage());
        }
        return null;
    }

    private Map<String, Map.Entry<Long, Long>> buildExistingIndex(List<Map<String, Object>> pipelineList) {
        Map<String, Map.Entry<Long, Long>> map = new HashMap<>(Math.max(16, pipelineList.size()*2));
        for (Map<String, Object> leadMap : pipelineList) {
            Object nameObj = leadMap.get("name");
            if (!(nameObj instanceof String s)) continue;
            String name = s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
            if (name.isEmpty()) continue;

            Long leadId = toLong(leadMap.get("id"));
            if (leadId == null) continue;

            Object embedded = leadMap.get("_embedded");
            if (!(embedded instanceof Map<?, ?> emb)) continue;

            Object contactsObj = emb.get("contacts");
            if (!(contactsObj instanceof List<?> list) || list.isEmpty()) continue;

            Object first = list.get(0);
            if (!(first instanceof Map<?, ?> cMap)) continue;

            Long contactId = toLong(cMap.get("id"));
            if (contactId == null) continue;

            map.put(name, new AbstractMap.SimpleEntry<>(leadId, contactId));
        }
        return map;
    }

    private int runBatchesIfAny(
            String sseId,
            List<Map<String, Object>> items,
            String url,
            HttpMethod method,
            HttpHeaders headers,
            String sectionTitle,
            String logPrefix,
            BatchProgress progress
    ) throws JsonProcessingException {
        if (items == null || items.isEmpty()) return 0; // секцию не показываем
        progressService.progress(sseId, String.format("▶ %s (элементов: %d)", sectionTitle, items.size()));
        return sendBatches(items, url, method, headers, logPrefix, progress);
    }

    private Map<String, Long> buildContactIndex(List<Map<String, Object>> contactList) {
        Map<String, Long> map = new HashMap<>(Math.max(16, contactList.size() * 2));

        for (Map<String, Object> contactMap : contactList) {
            Object nameObj = contactMap.get("name");
            if (!(nameObj instanceof String name) || name.isBlank()) {
                continue;
            }

            Long contactId = toLong(contactMap.get("id"));
            if (contactId == null) {
                continue;
            }

            map.put(name, contactId);
        }

        return map;
    }

    private Long toLong(Object o) {
        return (o instanceof Number n) ? n.longValue() : null;
    }

    private List<String> unionOrdered(List<String> contactCols, List<String> leadCols) {
        LinkedHashSet<String> set = new LinkedHashSet<>(contactCols);
        set.addAll(leadCols);
        return new ArrayList<>(set);
    }

    String normalize(String s) {
        return s == null
                ? ""
                : s.trim()                         // обрезаем края
                .replaceAll("\\s+", " ");
    }


    private List<Map<String, String>> project(List<Map<String, String>> unifiedRows, List<String> columns) {
        List<Map<String, String>> out = new ArrayList<>(unifiedRows.size());
        for (Map<String, String> row : unifiedRows) {
            Map<String, String> m = new LinkedHashMap<>(columns.size());
            for (String col : columns) {
                m.put(col, row.getOrDefault(col, ""));
            }
            out.add(m);
        }
        return out;
    }

    private Long extractLeadIdSafely(Map<String, Object> lead) {
        if (lead == null) return null;
        Object id = lead.get("id");
        if (id instanceof Number) return ((Number) id).longValue();
        if (id instanceof String s && !s.isBlank()) {
            try { return Long.parseLong(s.trim()); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private Map<String, Object> buildComplexLead(
            Map<String, String> leadRow,
            Map<String, CustomField> leadFieldIdsAndTypes,
            Map<String, String> contractRow,
            Map<String, CustomField> contactFieldIdsAndTypes,
            String name,
            Long primary_id,
            Long responsibleUserId
    ) {

        Map<String, Object> lead = leadService.buildLeadCreate(name, leadRow, leadFieldIdsAndTypes, primary_id, responsibleUserId, null);
        Map<String, Object> contact = contactService.buildContactCreate(name, contractRow, contactFieldIdsAndTypes);

        Map<String, Object> embedded = Map.of("contacts", List.of(contact));
        lead.put("_embedded", embedded);

        return lead;
    }

    private static String cleanToken(String s) {
        if (s == null) return "";
        String t = s.replaceAll("[^\\p{L}\\p{N}]+", "");
        return t.toLowerCase(Locale.ROOT);
    }

    // Ключ для контактов (порядок Ф/И/О не важен)
    private static String makeContactNameKey(String anyOrderFio) {
        if (anyOrderFio == null) return "";
        String[] raw = anyOrderFio.trim().split("\\s+");
        List<String> tokens = new ArrayList<>();
        for (String r : raw) {
            String c = cleanToken(r);
            if (!c.isEmpty()) tokens.add(c);
        }
        if (tokens.isEmpty()) return "";
        Collections.sort(tokens);                 // независим от порядка
        return String.join(" ", tokens);
    }

    // вариант по трём полям из Excel
    private static String makeContactNameKey(String last, String first, String middle) {
        List<String> tokens = new ArrayList<>(3);
        if (last   != null && !last.isBlank())   tokens.add(cleanToken(last));
        if (first  != null && !first.isBlank())  tokens.add(cleanToken(first));
        if (middle != null && !middle.isBlank()) tokens.add(cleanToken(middle));
        tokens.removeIf(String::isEmpty);
        if (tokens.isEmpty()) return "";
        Collections.sort(tokens);
        return String.join(" ", tokens);
    }

    private static String asString(Object o) { return (o instanceof String s) ? s : null; }

    private Map<String, Long> buildContactIndexByKey(List<Map<String, Object>> contacts) {
        Map<String, Long> map = new HashMap<>(Math.max(16, contacts.size() * 2));
        for (Map<String, Object> c : contacts) {
            Long id = toLong(c.get("id"));
            if (id == null) continue;

            // пробуем найти Ф/И/О по отдельности; если их нет — падаем на name
            String last   = asString(c.get("last_name"));
            String first  = asString(c.get("first_name"));
            String middle = asString(c.get("middle_name"));

            String key;
            if ((last != null && !last.isBlank()) || (first != null && !first.isBlank()) || (middle != null && !middle.isBlank())) {
                key = makeContactNameKey(last, first, middle);
            } else {
                String name = asString(c.get("name"));
                if (name == null || name.isBlank()) continue;
                key = makeContactNameKey(name);
            }

            if (!key.isBlank()) {
                map.putIfAbsent(key, id);
            }
        }
        return map;
    }

}