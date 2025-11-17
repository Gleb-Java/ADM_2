package adm.config;

import jakarta.servlet.Filter;                 // <-- вот этот импорт нужен
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class MetricsFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        ContentCachingResponseWrapper response =
                new ContentCachingResponseWrapper((HttpServletResponse) res);

        long start = System.nanoTime();
        try {
            chain.doFilter(req, response);
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            int size = response.getContentSize(); // может быть -1 при chunked
            log.info("{} {} -> {} in {} ms, payload={} KB",
                    request.getMethod(), request.getRequestURI(), response.getStatus(),
                    ms, size > 0 ? size/1024 : -1);
            response.copyBodyToResponse(); // обязательно!
        }
    }
}
