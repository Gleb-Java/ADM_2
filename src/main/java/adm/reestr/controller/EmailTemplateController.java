package adm.reestr.controller;

import adm.reestr.model.EmailTemplate;
import adm.reestr.services.EmailTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/emailTemplate")
@RequiredArgsConstructor
public class EmailTemplateController {

    private final EmailTemplateService emailTemplateService;

    @GetMapping("/getEmailTemplate")
    public ResponseEntity<EmailTemplate> getEmailTemplate(@RequestParam String name) {
        return emailTemplateService.findByTemplateName(name)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found"));
    }

    @GetMapping("/getAllEmailTemplates")
    public List<EmailTemplate> getAllEmailTemplates() {
        return emailTemplateService.findAll();
    }

    @PostMapping("/deleteEmailTemplate/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmailTemplate(@PathVariable Long id) {
        emailTemplateService.deleteById(id);
    }

    @PostMapping("/createEmailTemplate")
    public void createEmailTemplate(@RequestBody EmailTemplate emailTemplate) {
        emailTemplateService.create(emailTemplate);
    }

    @PostMapping("/updateEmailTemplate/{id}")
    public void updateEmailTemplate(@PathVariable Long id, @RequestBody EmailTemplate emailTemplate) {
        emailTemplateService.update(id, emailTemplate);
    }

}
