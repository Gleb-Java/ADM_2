package adm.reestr.repository;

import adm.reestr.model.DocumentFileData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DocumentFileDataRepository extends JpaRepository<DocumentFileData, UUID> {
}