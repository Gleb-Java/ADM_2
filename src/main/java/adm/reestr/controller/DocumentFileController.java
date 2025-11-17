package adm.reestr.controller;

import adm.reestr.Util.FileCompressionService;
import adm.reestr.model.DocumentFileData;
import adm.reestr.repository.DocumentFileDataRepository;
import adm.reestr.repository.DocumentFileRepository;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.DocumentStatus;
import adm.reestr.model.DocumentFile;
import adm.reestr.model.View;
import adm.reestr.services.DocumentFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/documentFile")
@RequiredArgsConstructor
public class DocumentFileController {

    private final DocumentFileService documentFileService;
    private final DocumentFileRepository documentFileRepository;
    private final DocumentFileDataRepository documentFileDataRepository;
    private final FileCompressionService fileCompressionService;

    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        DocumentFile file = documentFileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        DocumentFileData data = documentFileDataRepository.findById(id)
                .orElse(null);
        if (data == null || data.getData() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        byte[] decompressed = fileCompressionService.decompress(data.getData());

        String ext = file.getExtension() == null ? "" : file.getExtension().toLowerCase();
        String contentType = switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "webp" -> "image/webp";
            default -> "application/octet-stream";
        };

        ContentDisposition disposition = ContentDisposition
                .inline()
                .filename(file.getDocumentName(), StandardCharsets.UTF_8) // <-- важно
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(decompressed);
    }

    @PostMapping("/deleteById")
    public ResponseEntity<DocumentFile> deleteDocumentFile(@RequestBody Map<String, UUID> body) {
        documentFileService.deleteById(body.get("id"));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/changeStatus")
    public ResponseEntity<DocumentFile> changeStatusDocumentFile(@RequestBody  Map<String, Object> body) {
        UUID uuid = UUID.fromString(body.get("uuid").toString());
        DocumentStatus status = DocumentStatus.valueOf(body.get("documentStatus").toString());
        documentFileService.changeStatus(uuid, status);
        return ResponseEntity.ok().build();
    }
}
