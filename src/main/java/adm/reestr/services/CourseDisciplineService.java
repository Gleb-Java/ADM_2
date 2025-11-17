package adm.reestr.services;

import adm.reestr.repository.CourseDisciplineRepository;
import adm.reestr.model.CourseDiscipline;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CourseDisciplineService {

    private final CourseDisciplineRepository courseDisciplineRepository;

    @Transactional
    public void deleteById(Long id) {
        courseDisciplineRepository.deleteById(id);
    }

    public CourseDiscipline findById(Long id) {
        return courseDisciplineRepository.findById(id);
    }

    public void delete(CourseDiscipline courseDiscipline) {
        courseDisciplineRepository.delete(courseDiscipline);
    }

    public CourseDiscipline save(CourseDiscipline courseDiscipline) {
        return courseDisciplineRepository.save(courseDiscipline);
    }
}
