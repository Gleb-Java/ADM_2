package adm.reestr.services;

import adm.reestr.model.Diploma;
import adm.reestr.repository.DiplomaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiplomaService {

    private final DiplomaRepository diplomaRepository;

    public void create(Diploma diploma) {
        diplomaRepository.save(diploma);
    }

    public void delete(Diploma diploma) {
        diplomaRepository.delete(diploma);
    }

    public Diploma findById(UUID uuid) {
        return diplomaRepository.findByUuid(uuid);
    }

    public void save(Diploma diploma) {
        diplomaRepository.save(diploma);
    }
}
