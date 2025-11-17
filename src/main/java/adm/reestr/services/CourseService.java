package adm.reestr.services;

import adm.reestr.repository.CourseRepository;
import adm.reestr.model.Course;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;

    public void save(Course course) {
        courseRepository.save(course);
    }

    public Course findById(int id) {
        return courseRepository.findById(id);
    }

    public List<Course> findAll(Sort sort) {
        return courseRepository.findAll(sort);
    }
    public void delete(Course course) {
        courseRepository.delete(course);
    }

    public void deleteById(int id) {
        courseRepository.deleteById(id);
    }

    public void updateCourseDuration(Course course) {
        Integer hours = course.getNumberOfHours();
        if (hours == null) {
            // Можно задать значение по умолчанию или выбросить исключение
            course.setCourseDuration(0);
            return;
        }

        if (hours == 16) {
            course.setCourseDuration(3);  // 3 дня
        } else if (hours == 40) {
            course.setCourseDuration(7);  // 1 неделя = 7 дней
        } else if (hours == 72) {
            course.setCourseDuration(14); // 2 недели = 14 дней
        } else if (hours == 120 || hours == 144) {
            course.setCourseDuration(28); // 4 недели = 28 дней
        } else if (hours >= 250 && hours <= 400) {
            course.setCourseDuration(56); // 8 недель = 56 дней
        } else if (hours >= 500 && hours <= 1000) {
            course.setCourseDuration(168); // 24 недели = 168 дней
        } else if (hours > 1000) {
            course.setCourseDuration(224); // 32 недели = 224 дня
        } else {
            // Если количество часов не попадает ни в один диапазон, можно установить значение по умолчанию
            course.setCourseDuration(0);
        }
    }

    @Transactional
    public void restoreById(int id){
        courseRepository.restoreById(id);
    }
}
