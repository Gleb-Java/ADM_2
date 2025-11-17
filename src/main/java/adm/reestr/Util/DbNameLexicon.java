package adm.reestr.Util;

import adm.reestr.services.NameLexiconService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DbNameLexicon implements LocalNameExtractor.NameLexicon {

    private final NameLexiconService service;

    // Волатильные, чтобы читатели всегда видели актуальные ссылки на наборы
    private volatile Set<String> firstNorm = Set.of();
    private volatile Set<String> lastNorm  = Set.of();

    @PostConstruct
    public void init() { reload(); }

    /** Публичный метод — можно дергать вручную после массовых апдейтов. */
    public void reload() {
        // Загружаем нормализованные формы из БД
        Set<String> f = service.loadAllFirstNorm();
        Set<String> l = service.loadAllLastNorm();
        // Делаем неизменяемыми и атомарно публикуем новые ссылки
        this.firstNorm = Collections.unmodifiableSet(f);
        this.lastNorm  = Collections.unmodifiableSet(l);
    }

    /** Периодическое авто-обновление (опционально). */
    @Scheduled(fixedDelayString = "${names.lexicon.refresh-ms:300000}") // раз в 5 минут
    public void scheduledReload() { reload(); }

    // ===== реализация интерфейса LocalNameExtractor.NameLexicon =====
    @Override public boolean hasLastName(String normalized)  { return lastNorm.contains(normalized); }
    @Override public boolean hasFirstName(String normalized) { return firstNorm.contains(normalized); }
    @Override public Set<String> lastNames()                 { return lastNorm; }
    @Override public Set<String> firstNames()                { return firstNorm; }
}
