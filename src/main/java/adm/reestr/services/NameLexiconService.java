package adm.reestr.services;

import adm.reestr.Util.LocalNameExtractor;
import adm.reestr.enums.NameLexemeType;
import adm.reestr.model.NameLexeme;
import adm.reestr.repository.NameLexemeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class NameLexiconService {
    private final NameLexemeRepository repo;

    @Transactional
    public NameLexeme upsertFirst(String value) {
        return upsert(NameLexemeType.FIRST, value);
    }

    @Transactional
    public NameLexeme upsertLast(String value) {
        return upsert(NameLexemeType.LAST, value);
    }

    @Transactional(readOnly = true)
    public Set<String> loadAllFirstNorm() {
        return new HashSet<>(repo.findAllNormByType(NameLexemeType.FIRST));
    }

    @Transactional(readOnly = true)
    public Set<String> loadAllLastNorm() {
        return new HashSet<>(repo.findAllNormByType(NameLexemeType.LAST));
    }

    // общий апсерт
    @Transactional
    public NameLexeme upsert(NameLexemeType type, String raw) {
        String norm = normalize(raw);
        return repo.findByTypeAndValueNorm(type, norm)
                .orElseGet(() -> {
                    NameLexeme e = new NameLexeme();
                    e.setType(type);
                    e.setValue(raw);        // preSave заполнит valueNorm, если оставишь эту логику
                    e.setValueNorm(norm);   // или ставь вручную
                    try { return repo.save(e); }
                    catch (DataIntegrityViolationException dup) {
                        return repo.findByTypeAndValueNorm(type, norm).orElseThrow();
                    }
                });
    }

    private static String normalize(String s) {
        return s == null ? "" :
                s.toLowerCase(new java.util.Locale("ru"))
                        .replace('ё','е')
                        .trim()
                        .replaceAll("\\s+"," ");
    }
}

