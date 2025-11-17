package adm.reestr.repository;

import adm.reestr.model.ContractStudent;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ContractStudentRepository extends JpaRepository<ContractStudent, Integer>,
        JpaSpecificationExecutor<ContractStudent> {
    List<ContractStudent> findByContract_Id(int contract_id);

    // Найти все связи по id студента
    List<ContractStudent> findByStudent_Id(UUID studentId);

    // Найти конкретную связь по id контракта и id студента
    ContractStudent findByContract_IdAndStudent_Id(int contract_id, UUID student_id);

    ContractStudent findById(Long id);



}