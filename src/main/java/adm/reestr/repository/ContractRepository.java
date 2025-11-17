package adm.reestr.repository;

import adm.reestr.enums.ContractType;
import adm.reestr.model.Contract;
import adm.reestr.model.ContractStudent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Integer>, JpaSpecificationExecutor<Contract> {
    Contract findById(Long id);
    boolean existsByTypeAndNumber(ContractType type, String number);
    Optional<Contract> findByTypeAndNumber(ContractType type, String number);
}
