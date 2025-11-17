package adm.amocrm.service;

import adm.amocrm.dto.TokenResponse;
import adm.amocrm.store.TokenStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ContractSyncService {

    private final RestTemplate restTemplate;
    private final TokenStore tokenStore;
    private final ObjectMapper objectMapper;

    @Value("${amocrm.base-url}")
    private String baseUrl;

    public ContractSyncService(RestTemplate restTemplate,
                               TokenStore tokenStore,
                               ObjectMapper objectMapper) {
        this.restTemplate   = restTemplate;
        this.tokenStore     = tokenStore;
        this.objectMapper   = objectMapper;
    }

    public List<Map<String, Object>> fetchAllContacts() throws JsonProcessingException {
        List<Map<String, Object>> allContacts = new ArrayList<>();
        int page = 1;
        final int LIMIT = 250;

        TokenResponse token = tokenStore.get("default");
        if (token == null) {
            return allContacts;
        }

        while (true) {
            String url = String.format(
                    "%s/api/v4/contacts?page=%d&limit=%d",
                    baseUrl, page, LIMIT
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token.getAccessToken());
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            HttpEntity<Void> request = new HttpEntity<>(headers);

            ResponseEntity<String> resp;
            try {
                resp = restTemplate.exchange(url, HttpMethod.GET, request, String.class);
            } catch (RestClientException ex) {
                break; // обрываем цикл при ошибке
            }

            String body = resp.getBody();
            if (resp.getStatusCode() == HttpStatus.NO_CONTENT || body == null || body.isBlank()) {
                break;
            }

            JsonNode root = objectMapper.readTree(body);
            JsonNode arr  = root.path("_embedded").path("contacts");
            if (!arr.isArray() || arr.isEmpty()) {
                break;
            }

            for (JsonNode contact : arr) {
                long id   = contact.path("id").asLong();
                String name = contact.path("name").asText("");

                Map<String,Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("name", name);

                // Пример: можно вытащить телефоны
                JsonNode customFields = contact.path("custom_fields_values");
                if (customFields.isArray()) {
                    for (JsonNode cf : customFields) {
                        String code = cf.path("field_code").asText();
                        if ("PHONE".equalsIgnoreCase(code)) {
                            JsonNode values = cf.path("values");
                            if (values.isArray() && !values.isEmpty()) {
                                row.put("phone", values.get(0).path("value").asText(""));
                            }
                        }
                        if ("EMAIL".equalsIgnoreCase(code)) {
                            JsonNode values = cf.path("values");
                            if (values.isArray() && !values.isEmpty()) {
                                row.put("email", values.get(0).path("value").asText(""));
                            }
                        }
                    }
                }

                allContacts.add(row);
            }

            // Если элементов меньше лимита — значит, это последняя страница
            if (arr.size() < LIMIT) break;
            page++;
        }

        return allContacts;
    }
}