package adm.amocrm.controller;

import adm.amocrm.dto.TokenResponse;
import adm.amocrm.service.OAuthService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/amo")
public class AmoCrmController {

    private final RestTemplate restTemplate;
    private final OAuthService oauthService;
    private final ObjectMapper objectMapper;    // внедряем Jackson


    @Value("${amocrm.base-url}")
    private String baseUrl;


    private HttpHeaders createAuthHeaders() {
        TokenResponse tokens = oauthService.getValidToken();
        if (tokens == null) {
            return null;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(tokens.getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @GetMapping("/pipelines")
    public ResponseEntity<?> getPipelines() throws JsonProcessingException {
        // 1) Запрос в amoCRM
        String url = String.format("%s/api/v4/leads/pipelines?with=stages", baseUrl);

        HttpHeaders headers = createAuthHeaders();
        if (headers == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token not found");
        }
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<String> resp;
        try {
            resp = restTemplate.exchange(url, HttpMethod.GET, request, String.class);
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("Error calling amoCRM: " + ex.getMessage());
        }
        String body = resp.getBody();
        if (body == null || body.isBlank()) {
            return ResponseEntity.ok(List.of());
        }

        // 2) Парсим ответ
        JsonNode root      = objectMapper.readTree(body);
        JsonNode pipesArr  = root.path("_embedded").path("pipelines");
        if (!pipesArr.isArray()) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("Unexpected format from amoCRM");
        }

        // 3) Собираем результат
        List<Map<String, Object>> result = new ArrayList<>();
        for (JsonNode pipe : pipesArr) {
            long pipeId   = pipe.path("id").asLong();
            String pipeName = pipe.path("name").asText("");

            // Извлекаем этапы
            List<Map<String, Object>> stages = new ArrayList<>();
            JsonNode statusesArr = pipe.path("_embedded").path("statuses");
            if (statusesArr.isArray()) {
                for (JsonNode st : statusesArr) {
                    long stageId   = st.path("id").asLong();
                    String stageName = st.path("name").asText("");
                    stages.add(Map.of(
                            "id",   stageId,
                            "name", stageName
                    ));
                }
            }

            // Пакуем в одну мапу
            Map<String,Object> mp = new LinkedHashMap<>();
            mp.put("id",     pipeId);
            mp.put("name",   pipeName);
            mp.put("stages", stages);

            result.add(mp);
        }
        // 4) Отдаём клиенту
        return ResponseEntity.ok(result);
    }

    @GetMapping("/deals")
    public ResponseEntity<String> getDeals() {
        String url = String.format("%s/api/v4/leads", baseUrl);
        HttpHeaders headers = createAuthHeaders();
        if (headers == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token not found");
        }
        HttpEntity<Void> request = new HttpEntity<>(headers);
        try {
            String body = restTemplate.exchange(url, HttpMethod.GET, request, String.class).getBody();
            return ResponseEntity.ok().body(body);
        } catch (HttpClientErrorException.Unauthorized ex) {
            TokenResponse refreshed = oauthService.refreshToken(oauthService.getValidToken().getRefreshToken());
            HttpHeaders retryHeaders = new HttpHeaders();
            retryHeaders.setBearerAuth(refreshed.getAccessToken());
            retryHeaders.setContentType(MediaType.APPLICATION_JSON);
            String body = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(retryHeaders), String.class).getBody();
            return ResponseEntity.ok().body(body);
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("Error calling amoCRM: " + ex.getMessage());
        }
    }

    @GetMapping("/contacts")
    public ResponseEntity<String> getContacts() {
        String url = String.format("%s/api/v4/contacts", baseUrl);
        HttpHeaders headers = createAuthHeaders();
        if (headers == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token not found");
        }
        HttpEntity<Void> request = new HttpEntity<>(headers);        try {
            String body = restTemplate.exchange(url, HttpMethod.GET, request, String.class).getBody();
            return ResponseEntity.ok().body(body);
        } catch (HttpClientErrorException.Unauthorized ex) {
            // TODO: refresh token logic
            return ResponseEntity.status(401).body("Unauthorized: " + ex.getMessage());
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("Error calling amoCRM: " + ex.getMessage());
        }
    }

    @GetMapping("/users")
    public ResponseEntity<?> getUsers(
            @org.springframework.web.bind.annotation.RequestParam(name = "with", required = false, defaultValue = "role,groups") String with,
            @org.springframework.web.bind.annotation.RequestParam(name = "page", required = false) Integer page,
            @org.springframework.web.bind.annotation.RequestParam(name = "limit", required = false) Integer limit,
            @org.springframework.web.bind.annotation.RequestParam(name = "all", required = false, defaultValue = "false") boolean all
    ) {
        HttpHeaders headers = createAuthHeaders();
        if (headers == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token not found");
        }

        final int lim = (limit != null && limit > 0 && limit <= 250) ? limit : 250; // максимум 250
        int pg = (page != null && page > 0) ? page : 1;

        List<Map<String, Object>> result = new ArrayList<>();

        while (true) {
            try {
                String url = String.format("%s/api/v4/users?with=%s&page=%d&limit=%d",
                        baseUrl,
                        java.net.URLEncoder.encode(with, java.nio.charset.StandardCharsets.UTF_8),
                        pg, lim);

                ResponseEntity<String> resp = restTemplate.exchange(
                        url, HttpMethod.GET, new HttpEntity<>(headers), String.class);

                String body = resp.getBody();
                if (body == null || body.isBlank()) break;

                JsonNode root = objectMapper.readTree(body);
                JsonNode arr = root.path("_embedded").path("users");
                if (!arr.isArray() || arr.size() == 0) break;

                // Парсим пользователей в упрощённый вид
                for (JsonNode u : arr) {
                    long id = u.path("id").asLong();
                    String name = u.path("name").asText("");
                    String email = u.path("email").asText(null);
                    String phone = u.path("phone").asText(null);
                    boolean isActive = u.path("is_active").asBoolean(true);
                    boolean isAdmin = u.path("is_admin").asBoolean(false);

                    // Попробуем вытащить роль (обычно есть role_id и/или _embedded.role)
                    Long roleId = u.hasNonNull("role_id") ? u.path("role_id").asLong() : null;
                    String roleName = null;
                    JsonNode roleNode = u.path("_embedded").path("role");
                    if (roleNode.isObject()) {
                        roleName = roleNode.path("name").asText(null);
                        if (roleId == null && roleNode.hasNonNull("id")) {
                            roleId = roleNode.path("id").asLong();
                        }
                    }

                    // Группа (если включили with=groups)
                    Long groupId = u.hasNonNull("group_id") ? u.path("group_id").asLong() : null;
                    String groupName = null;
                    JsonNode groupNode = u.path("_embedded").path("group");
                    if (groupNode.isObject()) {
                        groupName = groupNode.path("name").asText(null);
                        if (groupId == null && groupNode.hasNonNull("id")) {
                            groupId = groupNode.path("id").asLong();
                        }
                    }

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", id);
                    row.put("name", name);
                    row.put("email", email);
                    row.put("phone", phone);
                    row.put("is_active", isActive);
                    row.put("is_admin", isAdmin);
                    row.put("role_id", roleId);
                    row.put("role_name", roleName);
                    row.put("group_id", groupId);
                    row.put("group_name", groupName);

                    result.add(row);
                }

                // Если не просили «всех» — выходим после первой страницы
                if (!all) break;

                // Если вернулось меньше лимита — страниц больше нет
                if (arr.size() < lim) break;

                // Иначе идём на следующую страницу
                pg++;

            } catch (HttpClientErrorException.Unauthorized ex) {
                // 401: пробуем обновить токен и один раз повторить на этой же странице
                try {
                    TokenResponse refreshed = oauthService.refreshToken(oauthService.getValidToken().getRefreshToken());
                    headers = new HttpHeaders();
                    headers.setBearerAuth(refreshed.getAccessToken());
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    // на следующей итерации цикл выполнит повтор
                } catch (Exception e) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized and refresh failed: " + e.getMessage());
                }
            } catch (RestClientException e) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body("Error calling amoCRM: " + e.getMessage());
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body("Parse error: " + e.getMessage());
            }
        }
        return ResponseEntity.ok(result);
    }
}