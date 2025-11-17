package adm.config;

import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.SessionFactory;
import org.hibernate.stat.QueryStatistics;
import org.hibernate.stat.Statistics;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class HibernateStatsFilter implements Filter {

    private final EntityManagerFactory emf;

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {

        SessionFactory sf = emf.unwrap(SessionFactory.class);
        Statistics stats = sf.getStatistics();

        // на всякий случай включаем, если вдруг выключено
        if (!stats.isStatisticsEnabled()) {
            stats.setStatisticsEnabled(true);
        }

        // обнуляем статистику перед обработкой запроса
        stats.clear();

        long start = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            long totalMs = System.currentTimeMillis() - start;
            long queryCount = stats.getQueryExecutionCount();

            long totalQueryTime = 0L;
            for (String q : stats.getQueries()) {
                QueryStatistics qs = stats.getQueryStatistics(q);
                if (qs != null) {
                    totalQueryTime += qs.getExecutionAvgTime() * qs.getExecutionCount();
                }
            }

            String uri = (request instanceof HttpServletRequest http)
                    ? http.getRequestURI()
                    : "N/A";

            log.info(
                    "Hibernate stats for [{}]: totalRequest={} ms, queries={}, estQueriesTime={} ms",
                    uri, totalMs, queryCount, totalQueryTime
            );

            // при желании можно увидеть подробности по каждому запросу
            if (log.isDebugEnabled()) {
                for (String q : stats.getQueries()) {
                    QueryStatistics qs = stats.getQueryStatistics(q);
                    if (qs != null) {
                        log.debug(
                                "Query: [{}], execCount={}, avgTime={} ms, maxTime={} ms",
                                q,
                                qs.getExecutionCount(),
                                qs.getExecutionAvgTime(),
                                qs.getExecutionMaxTime()
                        );
                    }
                }
            }
        }
    }
}