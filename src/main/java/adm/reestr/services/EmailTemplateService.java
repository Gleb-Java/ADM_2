package adm.reestr.services;

import adm.reestr.model.EmailTemplate;
import adm.reestr.repository.EmailTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final EmailTemplateRepository emailTemplateRepository;

    public List<EmailTemplate> findAll() {
        return emailTemplateRepository.findAll();
    }

    public Optional<EmailTemplate> findById(Long id) {
        return emailTemplateRepository.findById(id);
    }

    public Optional<EmailTemplate> findByTemplateName(String templateKey) {
        return emailTemplateRepository.findByTemplateName(templateKey);
    }

    @Transactional
    public EmailTemplate create(EmailTemplate emailTemplate) {
        // если нужен upsert по ключу — можно проверять существование
        return emailTemplateRepository.save(emailTemplate);
    }

    @Transactional
    public EmailTemplate update(Long id, EmailTemplate payload) {
        EmailTemplate existing = emailTemplateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found"));
        existing.setTemplateName(payload.getTemplateName());
        existing.setSubject(payload.getSubject());
        existing.setBodyHtml(payload.getBodyHtml());
        return emailTemplateRepository.save(existing);
    }

    @Transactional
    public void deleteById(Long id) {
        if (!emailTemplateRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found");
        }
        emailTemplateRepository.deleteById(id);
    }
}
