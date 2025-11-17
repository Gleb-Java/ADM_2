package adm.reestr.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    /**
     * Метод обрабатывает GET-запросы по адресу "/login"
     * и возвращает имя шаблона "login", который Spring Boot автоматически
     * ищет в папке src/main/resources/templates/login.html.
     */
    @GetMapping("/login")
    public String showLoginPage() {
        return "login"; // Возвращаем имя шаблона без расширения
    }
}