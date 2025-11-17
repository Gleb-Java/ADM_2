package adm.reestr.controller;

import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.model.Course;
import adm.reestr.model.CourseDiscipline;
import adm.reestr.model.View;
import adm.reestr.services.CourseDisciplineService;
import adm.reestr.services.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.springframework.data.domain.Sort.Order.asc;
import static org.springframework.data.domain.Sort.Order.desc;

@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final CourseDisciplineService courseDisciplineService;

    @JsonView(View.CourseView.class)
    @GetMapping("/courses/getAll")
    public List<Course> getAllCourses() {
        return courseService.findAll(Sort.by(
                Sort.Order.asc("category"),
                Sort.Order.asc("courseName"),
                Sort.Order.asc("numberOfHours")
        ));
    }

    @PostMapping("/courses/add")
    public ResponseEntity<Void> addCourse(@RequestBody Course course) {
        System.out.println(course);
        if (!course.getCourseDisciplines().isEmpty()) {
            for (CourseDiscipline discipline : course.getCourseDisciplines()) {
                discipline.setCourse(course);  // Устанавливаем курс в дисциплину
            }
        }
        courseService.updateCourseDuration(course);
        courseService.save(course);
        return ResponseEntity.status(201).build();
    }

    @PostMapping("/courses/edit/{id}")
    public ResponseEntity<Void> updateCourse(@PathVariable Integer id, @RequestBody Course course) {
        System.out.println(course);

        Course courseToUpdate = courseService.findById(id);
        courseToUpdate.setNumberOfHours(course.getNumberOfHours());
        courseToUpdate.setPrice(course.getPrice());
        courseToUpdate.setAbbreviation(course.getAbbreviation());
        courseToUpdate.setCourseName(course.getCourseName());
        courseToUpdate.setCourseType(course.getCourseType());
        courseToUpdate.setCategory(course.getCategory());
        courseToUpdate.setFinalDocumentType(course.getFinalDocumentType());
        courseService.save(courseToUpdate);
        return ResponseEntity.status(201).build();
    }

    @PostMapping("/courses/delete/{id}")
    public ResponseEntity<Void> deleteCourse(@PathVariable int id) {
        Course course = courseService.findById(id);
        courseService.delete(course);
        return ResponseEntity.status(201).build();
    }

    @PostMapping("/courses/restore/{id}")
    public ResponseEntity<Void> restoreCourse(@PathVariable int id) {
        courseService.restoreById(id);
        return ResponseEntity.noContent().build(); // 204
    }

    @JsonView(View.CourseView.class)
    @PostMapping("/courses/{courseId}/addDiscipline")
    public ResponseEntity<CourseDiscipline> addDiscipline(
            @PathVariable int courseId,
            @RequestBody CourseDiscipline courseDiscipline) {

        Course course = courseService.findById(courseId);

        // Создаем новую дисциплину и сохраняем ее
        CourseDiscipline newDiscipline = new CourseDiscipline();
        newDiscipline.setDisciplineName(courseDiscipline.getDisciplineName());
        newDiscipline.setGradeType(courseDiscipline.getGradeType());
        newDiscipline.setNumberOfHours(courseDiscipline.getNumberOfHours());
        newDiscipline.setCourse(course);

        // Сохраняем дисциплину через сервис
        CourseDiscipline savedDiscipline = courseDisciplineService.save(newDiscipline);

        // Добавляем в курс
        course.getCourseDisciplines().add(savedDiscipline);
        courseService.save(course);

        return ResponseEntity.ok(savedDiscipline);
    }
}