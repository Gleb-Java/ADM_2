package adm.reestr.repository;

import adm.reestr.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface StudentRepository extends JpaRepository<Student, Integer>, JpaSpecificationExecutor<Student> {
    Student findById(UUID id);
    Student findBySnils(String snils);
    Student findTopByOrderByLoginDesc();
    Student findByLogin(String login);
}
