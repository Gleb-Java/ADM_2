package adm.amocrm.service;

import adm.amocrm.dto.TokenResponse;
import adm.amocrm.store.TokenStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.List;
import java.util.Map;

@Service
public class LeadSyncService {

    private final RestTemplate restTemplate;
    private final TokenStore tokenStore;
    private final ObjectMapper objectMapper;

    @Value("${amocrm.base-url}")
    private String baseUrl;

    public LeadSyncService(RestTemplate restTemplate,
                           TokenStore tokenStore,
                           ObjectMapper objectMapper) {
        this.restTemplate   = restTemplate;
        this.tokenStore     = tokenStore;
        this.objectMapper   = objectMapper;
    }

    public List<Map<String, Object>> fetchLeadsInPipeline(Long pipelineId) throws JsonProcessingException {
        List<Map<String, Object>> allLeads = new ArrayList<>();
        int page = 1;
        final int LIMIT = 250;  // максимально разрешённый размер страницы

        TokenResponse token = tokenStore.get("default");
        if (token == null) {
            return allLeads;
        }


        while (true) {
            // добавляем параметры page и limit
            String url = String.format(
                    "%s/api/v4/leads?filter[pipeline_id]=%d&with=contacts&page=%d&limit=%d",
                    baseUrl, pipelineId, page, LIMIT
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token.getAccessToken());
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Void> request = new HttpEntity<>(headers);

            ResponseEntity<String> resp;
            try {
                resp = restTemplate.exchange(url, HttpMethod.GET, request, String.class);
            } catch (RestClientException ex) {
                break;
            }

            String body = resp.getBody();
            if (body == null || body.isBlank()) {
                break;
            }

            JsonNode root     = objectMapper.readTree(body);
            JsonNode leadsArr = root.path("_embedded").path("leads");
            if (!leadsArr.isArray() || leadsArr.isEmpty()) {
                // кончились записи
                break;
            }

            // конвертим страницу в список и добавляем к общему
            List<Map<String,Object>> pageList = objectMapper.convertValue(
                    leadsArr,
                    new TypeReference<List<Map<String,Object>>>() {}
            );
            allLeads.addAll(pageList);

            // готовимся к следующей странице
            page++;
        }

        return allLeads;
    }

}