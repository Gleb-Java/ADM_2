package adm.reestr.services;

import adm.reestr.Util.FileCompressionService;
import adm.reestr.model.DocumentFileData;
import adm.reestr.repository.DocumentFileDataRepository;
import adm.reestr.repository.DocumentFileRepository;
import adm.reestr.repository.DocumentSubmissionRepository;
import adm.reestr.enums.DocumentType;
import adm.reestr.model.ContractStudent;
import adm.reestr.model.DocumentFile;
import adm.reestr.model.DocumentSubmission;
import adm.reestr.model.Student;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentSubmissionService {

    private final DocumentSubmissionRepository documentSubmissionRepository;
    private final DocumentFileDataRepository documentFileDataRepository;
    private final ContractStudentService contractStudentService;
    private final FileCompressionService fileCompressionService;

    public void saveOrUpdateAll(
            Student student,
            Long contractStudentId,
            DocumentType documentType,
            List<DocumentFile> newFiles,
            String comment
    ) throws IOException {

        DocumentSubmission submission;

        if (documentType == DocumentType.APPLICATION) {
            ContractStudent cs = contractStudentService.findById(contractStudentId);
            if (!cs.getStudent().getId().equals(student.getId())) {
                throw new AccessDeniedException("Этот контракт не принадлежит данному студенту");
            }
            submission = documentSubmissionRepository
                    .findByStudentAndTypeAndContractStudent_Id(student, documentType, contractStudentId)
                    .orElseGet(() -> {
                        var ds = new DocumentSubmission();
                        ds.setStudent(student);
                        ds.setType(documentType);
                        ds.setContractStudent(cs);
                        return ds;
                    });
            submission.setContractStudent(cs);
            cs.setDocumentSubmission(submission);
        } else {
            submission = documentSubmissionRepository
                    .findByStudentAndType(student, documentType)
                    .orElseGet(() -> {
                        var ds = new DocumentSubmission();
                        ds.setStudent(student);
                        ds.setType(documentType);
                        return ds;
                    });
            submission.setContractStudent(null);
        }

        // 1. создаём DocumentFile, но БЕЗ DocumentFileData
        List<DocumentFile> createdFiles = new ArrayList<>();
        List<byte[]> createdRawBytes = new ArrayList<>();

        if (newFiles != null && !newFiles.isEmpty()) {
            submission.setComment(null);

            for (var f : newFiles) {
                var df = new DocumentFile();
                df.setSubmission(submission);
                df.setDocumentName(f.getDocumentName());
                df.setDocumentStatus(f.getDocumentStatus());
                df.setExtension(f.getExtension());

                submission.getFiles().add(df);

                createdFiles.add(df);
                createdRawBytes.add(f.getRawFileBytes());
            }
        } else if (comment != null && !comment.isBlank()) {
            submission.setComment(comment);
        }

        // 2. сохраняем submission + files, чтобы у df уже были id
        documentSubmissionRepository.save(submission);
        // ВАЖНО: именно flush, чтобы id реально сгенерировались до следующего блока
        documentSubmissionRepository.flush();

        // 3. создаём и сохраняем DocumentFileData для уже существующих df
        if (!createdFiles.isEmpty()) {
            List<DocumentFileData> dataList = new ArrayList<>(createdFiles.size());

            for (int i = 0; i < createdFiles.size(); i++) {
                DocumentFile df = createdFiles.get(i);
                byte[] raw = createdRawBytes.get(i);

                var data = new DocumentFileData();
                data.setFile(df);  // df уже persistent и с id
                byte[] compressed = fileCompressionService.compress(raw);
                data.setData(compressed);

                dataList.add(data);
            }

            documentFileDataRepository.saveAll(dataList);
        }
    }


    public List<DocumentSubmission> getAllForStudent(Student student) {
        return documentSubmissionRepository.findAllByStudentOrderByType(student);
    }
}
