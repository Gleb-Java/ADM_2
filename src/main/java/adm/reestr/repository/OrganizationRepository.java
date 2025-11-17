package adm.reestr.repository;

import adm.reestr.model.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, Integer> {
    public Organization findById(Long id);
    Organization findByInn(String name);
}
