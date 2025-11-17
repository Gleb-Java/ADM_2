package adm.reestr.controller;

import adm.reestr.model.CourseDiscipline;
import adm.reestr.services.CourseDisciplineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class CourseDisciplineController {

    private final CourseDisciplineService courseDisciplineService;

    @PostMapping("/courseDiscipline/delete")
    public ResponseEntity<Void> deleteCourseDiscipline(@RequestBody Long id) {
        courseDisciplineService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/courseDiscipline/edit/{id}")
    public ResponseEntity<Void> editCourseDiscipline(
            @PathVariable("id") Long id,
            @RequestBody CourseDiscipline courseDiscipline
    ) {
        CourseDiscipline existing = courseDisciplineService.findById(id);

        existing.setDisciplineName(courseDiscipline.getDisciplineName());
        existing.setGradeType(courseDiscipline.getGradeType());
        existing.setNumberOfHours(courseDiscipline.getNumberOfHours());

        courseDisciplineService.save(existing);
        return ResponseEntity.noContent().build();
    }
}