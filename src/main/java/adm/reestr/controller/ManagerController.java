package adm.reestr.controller;

import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.model.Manager;
import adm.reestr.model.View;
import adm.reestr.services.ManagerService;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class ManagerController {
    private final ManagerService managerService;

    @JsonView(View.ManagerView.class)
    @GetMapping("/managers/getAll")
    public List<Manager> getAllManagers() {
        return managerService.findAll();
    }

    @PostMapping("/managers/add")
    public ResponseEntity<Void> addManager(@RequestBody Manager manager) {
        managerService.save(manager); // Сохраняем менеджера
        return ResponseEntity.status(201).build(); // Возвращаем статус 201 Created
    }

    @PostMapping("/managers/delete/{id}")
    public ResponseEntity<Void> deleteManager(@PathVariable int id) {
        Manager manager = managerService.findById(id);
        managerService.delete(manager);
        return ResponseEntity.noContent().build(); // 204
    }

    @PostMapping("/managers/restore/{id}")
    public ResponseEntity<Void> restoreManager(@PathVariable int id) {
        managerService.restoreById(id);
        return ResponseEntity.noContent().build(); // 204
    }

    @PostMapping("/managers/update/{id}")
    public ResponseEntity<Void> updateManager(@PathVariable int id, @RequestBody Manager manager) {
        Manager managerToUpdate = managerService.findById(id);
        managerToUpdate.setManagerName(manager.getManagerName());
        managerService.save(managerToUpdate);
        return ResponseEntity.noContent().build();
    }
}