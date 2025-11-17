package adm.reestr.services;

import adm.reestr.repository.OrganizationRepository;
import adm.reestr.model.Organization;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;

    public List<Organization> getAllOrganizations() {
        return organizationRepository.findAll();
    }

    public void save(Organization organization) {
        organizationRepository.save(organization);
    }

    public Organization findById(Long id) {
        return organizationRepository.findById(id);
    }

    public Organization findByInn(String inn) {
        return organizationRepository.findByInn(inn);
    }
}
