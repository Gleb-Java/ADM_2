package adm.reestr.repository;

import adm.reestr.model.CourseDiscipline;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseDisciplineRepository extends JpaRepository<CourseDiscipline, Integer> {

    CourseDiscipline findById(Long id);
    void deleteById(Long id);
}
