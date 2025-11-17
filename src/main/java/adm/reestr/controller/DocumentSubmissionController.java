package adm.reestr.controller;

import adm.reestr.enums.DocumentStatus;
import adm.reestr.enums.DocumentType;
import adm.reestr.model.DocumentFile;
import adm.reestr.model.DocumentSubmission;
import adm.reestr.model.Student;
import adm.reestr.services.DocumentSubmissionService;
import adm.reestr.services.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentSubmissionController {

    private final DocumentSubmissionService documentSubmissionService;
    private final StudentService studentService;  // Сервис для получения текущего студента

    @GetMapping("/currentStudent")
    public List<DocumentSubmission> getAllForStudent(UUID uuid) {
        Student currentStudent = studentService.findById(uuid);
        return documentSubmissionService.getAllForStudent(currentStudent);
    }

    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> upload(
            @RequestParam("studentId") UUID studentId,
            @RequestParam(value = "contractId", required = false) Long contractId, // можно оставить, если ещё где-то нужен
            @RequestParam(value = "contractStudentId", required = false) Long contractStudentId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("docTypes") List<String> docTypes,
            @RequestParam(value = "comments", required = false) List<String> comments
    ) throws IOException {

        if (files.size() != docTypes.size()) {
            return ResponseEntity.badRequest().build();
        }

        final Student student = studentService.findById(studentId);

        Map<DocumentType, List<DocumentFile>> grouped = new EnumMap<>(DocumentType.class);
        for (int i = 0; i < files.size(); i++) {
            MultipartFile mf = files.get(i);
            String originalName = Optional.ofNullable(mf.getOriginalFilename()).orElse("file");
            String ext = originalName.contains(".")
                    ? originalName.substring(originalName.lastIndexOf('.') + 1) : "";

            long max = 128L * 1024 * 1024; // 128 МБ
            if (mf.getSize() <= 0 || mf.getSize() > max) {
                throw new IllegalArgumentException("Недопустимый размер файла: " + originalName);
            }

            DocumentType type = DocumentType.valueOf(docTypes.get(i));

            DocumentFile df = new DocumentFile();
            df.setDocumentName(originalName);
            df.setExtension(ext.toLowerCase(Locale.ROOT));
            df.setDocumentStatus(DocumentStatus.PENDING_REVIEW);
            df.setRawFileBytes(mf.getBytes());  // <-- кладём байты во временное поле
            grouped.computeIfAbsent(type, k -> new ArrayList<>()).add(df);
        }

        // Если среди типов есть APPLICATION — contractStudentId обязателен
        if (grouped.containsKey(DocumentType.APPLICATION) && contractStudentId == null) {
            return ResponseEntity.badRequest().build();
        }

        for (var entry : grouped.entrySet()) {
            DocumentType type = entry.getKey();
            List<DocumentFile> newFiles = entry.getValue();

            Long csId = (type == DocumentType.APPLICATION) ? contractStudentId : null;
            documentSubmissionService.saveOrUpdateAll(
                    student,
                    csId,           // ВАЖНО: сюда всегда идёт contractStudentId для APPLICATION
                    type,
                    newFiles,
                    null
            );
        }
        return ResponseEntity.ok().build();
    }
}
