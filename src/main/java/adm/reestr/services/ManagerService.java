package adm.reestr.services;

import adm.reestr.repository.ManagerRepository;
import adm.reestr.model.Manager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ManagerService {

    private final ManagerRepository managerRepository;

    public void save(Manager manager) {
        managerRepository.save(manager);
    }

    public List<Manager> findAll() {
        return managerRepository.findAll();
    }

    public void delete(Manager manager) {
        managerRepository.delete(manager);
    }

    public Manager findById(int id) {
        return managerRepository.findById(id);
    }

    @Transactional
    public void restoreById(int id) {
        managerRepository.restoreById(id);
    }
}
