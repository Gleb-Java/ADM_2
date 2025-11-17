package adm.amocrm.controller;


import adm.amocrm.dto.TokenResponse;
import adm.amocrm.service.OAuthService;
import adm.amocrm.store.TokenStore;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;

@Controller
public class OAuthController {
    @Value("${amocrm.client-id:}") private String clientId;
    @Value("${amocrm.base-url:}")    private String baseUrl;
    private final OAuthService oauthService;
    private final TokenStore tokenStore;

    public OAuthController(OAuthService oauthService, TokenStore tokenStore) {
        this.oauthService = oauthService;
        this.tokenStore = tokenStore;
    }

    // 1) Запуск OAuth: перенаправляем
    @GetMapping("/oauth/login")
    public void login(HttpServletResponse response, HttpSession session) throws IOException {
        // 1. Генерация параметра `state` — он нужен для защиты от CSRF‑атак
        String state = java.util.UUID.randomUUID().toString();

        session.setAttribute("oauth_state", state);

        // 2. Выбираем хост для OAuth:
        //    - "https://www.amocrm.ru" — российская версия,
        //    — "https://www.amocrm.com" — глобальная (Kommo).
        String oauthHost = "https://www.amocrm.ru";

        // 3. Формируем URL авторизации.
        //    Параметры:
        //    - client_id — идентификатор вашей интеграции,
        //    - state — случайная строка для безопасности,
        //    - mode=popup — используем popup‑окно вместо редиректа.
        String url = String.format(
                "%s/oauth?client_id=%s&state=%s&mode=popup",
                oauthHost, clientId, state
        );

        // 4. Выполняется переадресация браузера на amoCRM URL.
        response.sendRedirect(url);
    }

    // 2) Callback: принимаем code и сохраняем
    @GetMapping("/oauth/callback")
    public String handleOAuthCallback(
            @RequestParam("code") String code,
            @RequestParam("state") String state,
            HttpSession session
    ) throws Exception {
        // 1. Проверяем соответствие параметра state сохранённому значению
        String savedState = (String) session.getAttribute("oauth_state");
        if (savedState == null || !savedState.equals(state)) {
            throw new IllegalArgumentException("Invalid state parameter");
        }

        // После проверки можно удалить state из сессии
        session.removeAttribute("oauth_state");

        // 2. Получаем временный код авторизации (authorization code) из URL
        //    amoCRM перенаправляет сюда после успешного входа пользователя

        // 3. Обмениваем этот код на пару токенов — access и refresh
        TokenResponse tokenResponse = oauthService.exchangeCode(code);

        // 4. Сохраняем полученные токены в хранилище (TokenStore)
        tokenStore.save("default", tokenResponse);

        // 5. Перенаправляем пользователя на главную страницу вашего приложения ("/"),
        //    откуда начнётся работа с импортом данных из Excel
        return "redirect:/amocrm";
    }

    // 3) Диагностический эндпоинт для проверки токенов в хранилище
    @GetMapping("/oauth/tokens")
    @ResponseBody
    public TokenResponse getTokens() {
        return tokenStore.get("default");
    }
}