package adm.reestr.repository;

import adm.reestr.model.Group;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRepository  extends JpaRepository<Group, Integer> {
    Group findByName(String name);
}
