package adm.reestr.services;

import adm.reestr.repository.GroupRepository;
import adm.reestr.model.Group;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;

    public Group findByName(String name) {
        return groupRepository.findByName(name);
    }

    public void save(Group group) {
        groupRepository.save(group);
    }
}
