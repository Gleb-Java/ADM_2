package adm.reestr.repository;

import adm.reestr.enums.DocumentType;
import adm.reestr.model.DocumentSubmission;
import adm.reestr.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentSubmissionRepository extends JpaRepository<DocumentSubmission, Long> {

    Optional<DocumentSubmission> findByStudentAndType(Student student, DocumentType type);

    List<DocumentSubmission> findAllByStudent(Student student);

    List<DocumentSubmission> findAllByStudentOrderByType(Student student);

    Optional<DocumentSubmission> findByStudentAndTypeAndContractStudent_Id(Student student, DocumentType type, Long contractStudent_id);
}