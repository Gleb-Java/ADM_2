package adm.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MvcConfig implements WebMvcConfigurer {
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/reestr").setViewName("reestr/reestr");
        registry.addViewController("/student_info").setViewName("reestr/student_info");
        registry.addViewController("/contract_info").setViewName("reestr/contract_info");
        registry.addViewController("/document").setViewName("reestr/document");
        registry.addViewController("/profile").setViewName("reestr/profile/profile");
        registry.addViewController("/amocrm").setViewName("amocrm/excelImport");
        registry.addViewController("/add_new_contract").setViewName("reestr/add_new_contract");
        registry.addViewController("/set-password").setViewName("/set-password"); // опционально, для старых ссылок
        registry.addViewController("/settings").setViewName("reestr/settings");
    }
}
