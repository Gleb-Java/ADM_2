package adm.reestr.services;

import adm.reestr.repository.DocumentFileDataRepository;
import adm.reestr.repository.DocumentFileRepository;
import adm.reestr.enums.DocumentStatus;
import adm.reestr.model.DocumentFile;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentFileService {

    private final DocumentFileRepository documentFileRepository;
    private final DocumentFileDataRepository documentFileDataRepository;


    public DocumentFile findById(UUID id) {
        return documentFileRepository.findById(id)
                .orElse(null);
    }

    @Transactional
    public void deleteById(UUID id) {
        documentFileDataRepository.deleteById(id);
        documentFileRepository.deleteById(id);
    }

    public void changeStatus(UUID uuid, DocumentStatus status) {
        DocumentFile documentFile = documentFileRepository.findById(uuid)
                .orElseThrow();
        documentFile.setDocumentStatus(status);
        System.out.println(status);
        System.out.println(documentFile.getDocumentStatus());
        documentFileRepository.save(documentFile);
    }
}
