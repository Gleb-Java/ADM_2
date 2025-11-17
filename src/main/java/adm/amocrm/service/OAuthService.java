package adm.amocrm.service;

import adm.amocrm.dto.TokenResponse;
import adm.amocrm.store.TokenStore;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class OAuthService {
    @Value("${amocrm.client-id}")     private String clientId;
    @Value("${amocrm.client-secret}") private String clientSecret;
    @Value("${amocrm.redirect-uri}")  private String redirectUri;
    @Value("${amocrm.base-url}")      private String baseUrl;

    private final RestTemplate restTemplate;
    private final TokenStore tokenStore;

    public OAuthService(RestTemplate restTemplate, TokenStore tokenStore) {
        this.restTemplate = restTemplate;
        this.tokenStore = tokenStore;
    }

    @PostConstruct
    private void validate() {
        // Проверяем, что все настройки есть
        if (clientId.isBlank() || clientSecret.isBlank() ||
                redirectUri.isBlank() || baseUrl.isBlank()) {
            throw new IllegalStateException("Проверьте настройки OAuth2");
        }
    }

    /**
     * Первый обмен: меняем код авторизации на токены.
     */
    public TokenResponse exchangeCode(String code) {
        return requestToken("authorization_code", Map.of("code", code));
    }

    /**
     * Обновление токена: получаем новый access_token по refresh_token.
     */
    public TokenResponse refreshToken(String refreshToken) {
        return requestToken("refresh_token", Map.of("refresh_token", refreshToken));
    }

    /**
     * Возвращает актуальный токен, предварительно проверяя срок его действия.
     * При необходимости обновляет access-token по refresh-token и сохраняет
     * результат в {@link TokenStore}.
     */
    public TokenResponse getValidToken() {
        TokenResponse token = tokenStore.get("default");
        if (token == null) {
            return null;
        }

        long now = System.currentTimeMillis() / 1000L;
        long expiresAt = token.getServerTime() + token.getExpiresIn() - 60; // небольшой запас
        if (now >= expiresAt) {
            token = refreshToken(token.getRefreshToken());
        }
        return token;
    }

    /**
     * Общий метод запроса токена (чтобы не дублировать код).
     */
    private TokenResponse requestToken(String grantType, Map<String, String> extraParams) {
        String url = baseUrl + "/oauth2/access_token";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Основные параметры OAuth2
        Map<String, String> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("client_secret", clientSecret);
        body.put("grant_type", grantType);
        body.put("redirect_uri", redirectUri);

        // Добавляем специфичные параметры (code или refresh_token)
        body.putAll(extraParams);

        // Делаем запрос в amoCRM
        TokenResponse tr;
        try {
            tr = restTemplate.postForObject(url, new HttpEntity<>(body, headers), TokenResponse.class);
        } catch (RestClientException ex) {
            throw new RuntimeException("Error requesting token", ex);
        }
        // Сохраняем токен в хранилище
        tokenStore.save("default", tr);

        return tr;
    }
}