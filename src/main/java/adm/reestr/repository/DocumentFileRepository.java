package adm.reestr.repository;

import adm.reestr.model.DocumentFile;
import adm.reestr.model.DocumentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentFileRepository extends JpaRepository<DocumentFile, UUID> {

    List<DocumentFile> findAllBySubmission(DocumentSubmission submission);

    void deleteAllBySubmission(DocumentSubmission submission);


}