package adm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executor;

@EnableAsync
@Configuration
public class AsyncConfig {
    @Bean("mailExecutor")
    public Executor mailExecutor() {
        var ex = new org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor();
        ex.setCorePoolSize(2); ex.setMaxPoolSize(8); ex.setQueueCapacity(200);
        ex.setThreadNamePrefix("mail-"); ex.initialize(); return ex;
    }
}
