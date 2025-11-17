package adm.reestr.controller;

import adm.reestr.Util.JsonViewModelAdapter;
import adm.reestr.Util.MailTemplateUtils;
import adm.reestr.model.ContractStudent;
import adm.reestr.model.Diploma;
import adm.reestr.model.EmailTemplate;
import adm.reestr.services.ContractStudentService;
import adm.reestr.services.DiplomaService;
import adm.reestr.services.EmailTemplateService;
import adm.reestr.services.email.EmailTemplateRenderer;
import adm.reestr.services.email.MailService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.util.StopWatch;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/email")
@RequiredArgsConstructor
public class EmailController {

    private final ContractStudentService contractStudentService;
    private final EmailTemplateService emailTemplateService;
    private final EmailTemplateRenderer emailTemplateRenderer;
    private final JsonViewModelAdapter jsonViewModelAdapter;
    private final MailService mailService;
    private final DiplomaService diplomaService;

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendEmail(@RequestParam Long entityId,
                          @RequestParam Long emailTemplateId,
                          @RequestParam(required = false) UUID diplomaId) {

        // 1) сущность
        ContractStudent cs = contractStudentService.findById(entityId);
        String to = cs.getEmail();
        if (to == null || to.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is empty");
        }

        // 2) шаблон
        EmailTemplate tpl = emailTemplateService.findById(emailTemplateId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found"));

        // 3) модель
        Map<String, Object> model = new HashMap<>();
        model.put("contractstudent", cs);

        // 1) Ищем плейсхолдеры на "сыром" шаблоне, гибко
        String subjectRaw = tpl.getSubject();
        String bodyRaw    = tpl.getBodyHtml();

        boolean wantsAttach = hasPlaceholder(subjectRaw, bodyRaw, "diploma");
        boolean wantsShip   = hasPlaceholder(subjectRaw, bodyRaw, "diplomaTrackNumber")
                || hasPlaceholder(subjectRaw, bodyRaw, "diplomaShipDate");

// 2) А уже потом чистим сервисные
        String subjSrc = MailTemplateUtils.stripServicePlaceholders(subjectRaw);
        String bodySrc = MailTemplateUtils.stripServicePlaceholders(bodyRaw);
        Attachment attachment = null;

        if (diplomaId != null) {
            Diploma diploma = diplomaService.findById(diplomaId);

            // для «ship» — кладём в модель значения (без вложения)
            if (wantsShip && diploma != null) {
                if (diploma.getTrackNumber() != null) {
                    model.put("diplomaTrackNumber", diploma.getTrackNumber());
                }
                // какую дату считать "датой отправки" — можно issueDate или отдельное поле, если есть
                if (diploma.getIssueDate() != null) {
                    model.put("diplomaShipDate", diploma.getIssueDate());
                }
            }

            // для «attach» — прикладываем скан, если есть
            if (wantsAttach && diploma != null && diploma.getScanCopy() != null) {
                attachment = createAttachmentFromDiploma(diploma);
            }
        }

        // 4) рендер
        String subject = emailTemplateRenderer.renderString(subjSrc, model, false);
        String body    = emailTemplateRenderer.renderString(bodySrc, model, true);

        subject = MailTemplateUtils.stripServicePlaceholders(subject);
        body    = MailTemplateUtils.stripServicePlaceholders(body);

        if (MailTemplateUtils.hasUnresolvedNonServicePlaceholders(subject)
                || MailTemplateUtils.hasUnresolvedNonServicePlaceholders(body)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unresolved placeholders in template");
        }

        // 5) отправка
        if (attachment != null) {
            mailService.sendHtmlWithAttachment(to, subject, body, attachment);
        } else {
            mailService.sendHtml(to, subject, body);
        }
    }

    // утилита для поиска плейсхолдера
    private boolean containsPlaceholder(String s, String ph) {
        if (s == null || ph == null) return false;
        // упрощённо, без рег. выражений, чувствительно к регистру — если нужно, сделайте .toLowerCase()
        return s.contains(ph);
    }

    @GetMapping("/ping")
    public String ping() {
        return "EmailController OK";
    }

    @Setter
    @Getter
    public static class Attachment {
        private final String fileName;
        private final byte[] content;
        private final String mimeType;

        public Attachment(String fileName, byte[] content, String mimeType) {
            this.fileName = fileName;
            this.content = content;
            this.mimeType = mimeType;
        }

        // геттеры
    }

    private Attachment createAttachmentFromDiploma(Diploma diploma) {
        // Определяем MIME тип по содержимому
        String mimeType = detectMimeType(diploma.getScanCopy());

        // Генерируем имя файла
        String fileName = generateFileName(diploma, mimeType);

        return new Attachment(fileName, diploma.getScanCopy(), mimeType);
    }

    private String detectMimeType(byte[] data) {
        if (data == null || data.length < 4) return "application/octet-stream";

        // Проверка сигнатур файлов
        if (data[0] == (byte) 0x25 && data[1] == (byte) 0x50 && data[2] == (byte) 0x44 && data[3] == (byte) 0x46) {
            return "application/pdf";
        } else if (data[0] == (byte) 0x89 && data[1] == (byte) 0x50 && data[2] == (byte) 0x4E && data[3] == (byte) 0x47) {
            return "image/png";
        } else if (data[0] == (byte) 0xFF && data[1] == (byte) 0xD8) {
            return "image/jpeg";
        }

        return "application/octet-stream";
    }

    private String generateFileName(Diploma diploma, String mimeType) {
        String extension = getFileExtension(mimeType);
        String baseName = "diploma";

        // Используем серию и номер диплома, если они есть
        if (diploma.getDiplomaSeries() != null && diploma.getDiplomaNumber() != null) {
            baseName = "diploma_" + diploma.getDiplomaSeries() + "_" + diploma.getDiplomaNumber();
        } else if (diploma.getRegistrationNumber() != null) {
            baseName = "diploma_" + diploma.getRegistrationNumber();
        }

        return baseName + extension;
    }

    private String getFileExtension(String mimeType) {
        switch (mimeType) {
            case "application/pdf": return ".pdf";
            case "image/png": return ".png";
            case "image/jpeg": return ".jpg";
            default: return ".bin";
        }
    }

    private static final Pattern PH(String name) {
        // ${   name   } — допускаем пробелы, без учёта регистра
        return Pattern.compile("\\$\\{\\s*" + Pattern.quote(name) + "\\s*\\}",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static boolean hasPlaceholder(String... textsAndName) {
        // последняя строка — имя плейсхолдера
        String name = textsAndName[textsAndName.length - 1];
        Pattern p = PH(name);
        for (int i = 0; i < textsAndName.length - 1; i++) {
            String s = textsAndName[i];
            if (s != null && p.matcher(s).find()) return true;
        }
        return false;
    }

}
