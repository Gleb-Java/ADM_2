package adm.reestr.controller;

import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.model.Student;
import adm.reestr.model.View;
import adm.reestr.services.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @JsonView(View.StudentView.class)
    @GetMapping("/student_info")
    public ResponseEntity<Student> getStudentInfo(
            @RequestParam(required = false) UUID id,
            @RequestParam(required = false) String snils) {
        if (id != null) {
            return ResponseEntity.ok(studentService.findById(id));
        } else if (snils != null) {
            return ResponseEntity.ok(studentService.findBySnils(snils));
        } else {
            return ResponseEntity.badRequest().build(); // Если не передан ни один параметр
        }
    }

    @JsonView(View.StudentView.class)
    @GetMapping("/students/latest")
    public List<Student> getLatestStudents(@RequestParam(defaultValue = "20") int limit) {
        return studentService.getLatestStudents(limit);
    }

    @JsonView(View.StudentView.class)
    @GetMapping("/students/gatStudents")
    public List<Student> getStudents(@RequestParam String searchRequest) {
        System.out.println(searchRequest);

        List<Student> studentList = splitSearchRequest(searchRequest);

        List<Student> finalStudentList = new ArrayList<>();

        for (Student student : studentList) {
            // Передаем студента напрямую, если метод принимает именно объект Student
            System.out.println(student);
            List<Student> result = studentService.getStudentList(student); // Используем правильный метод
            if (result != null) {
                finalStudentList.addAll(result); // Добавляем только непустые результаты
            }
        }

        return finalStudentList;
    }

    @JsonView(View.StudentView.class)
    @PostMapping("/students/edit")
    public void editStudent(Student student) {
        studentService.save(student);
    }

    public List<Student> splitSearchRequest(String searchRequest) {
        // Регулярное выражение для ФИО, с акцентом на отчество
        String fioRegex = "^(?<patronymic>[А-ЯЁ][а-яё]+(?:ич|на))? ?(?<word1>[А-ЯЁ][а-яё]+)? ?(?<word2>[А-ЯЁ][а-яё]+)?";
        // Остальные данные

        Pattern fioPattern = Pattern.compile(fioRegex);
        Matcher fioMatcher = fioPattern.matcher(searchRequest);

        List<Student> students = new ArrayList<>();

        // Обрабатываем ФИО
        String patronymic = null;
        String word1 = null;
        String word2 = null;

        if (fioMatcher.find()) {
            patronymic = fioMatcher.group("patronymic");
            word1 = fioMatcher.group("word1");
            word2 = fioMatcher.group("word2");
        }

        // Создаем два варианта интерпретации
        if (word1 != null && word2 != null) {
            // Вариант 1: word1 - фамилия, word2 - имя
            Student student1 = new Student();
            student1.setLastName(word1);
            student1.setFirstName(word2);
            student1.setPatronymic(patronymic);
            students.add(student1);

            // Вариант 2: word2 - фамилия, word1 - имя
            Student student2 = new Student();
            student2.setLastName(word2);
            student2.setFirstName(word1);
            student2.setPatronymic(patronymic);
            students.add(student2);
        } else if (word1 != null) {
            // Если только одно слово, создаем два варианта:

            // Вариант 1: считаем это фамилией
            Student student1 = new Student();
            student1.setLastName(word1);
            student1.setFirstName(null);
            student1.setPatronymic(patronymic);
            students.add(student1);

            // Вариант 2: считаем это именем, а фамилию оставляем пустой
            Student student2 = new Student();
            student2.setLastName(null);
            student2.setFirstName(word1);
            student2.setPatronymic(patronymic);
            students.add(student2);
        } else if (word1 == null && word2 == null){
            Student student1 = new Student();
            student1.setLastName(null);
            student1.setFirstName(null);
            student1.setPatronymic(patronymic);
            students.add(student1);
        }

        String otherRegex = "(?<birthdate>\\d{2}\\.\\d{2}\\.\\d{4})" +
                "|(?<phone>\\d{11}|(?:\\+7|8)\\d{10}|\\d{3}-\\d{3}-\\d{3})" +
                "|(?<email>[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})" +
                "|(?<snils>\\d{3}-\\d{3}-\\d{3} \\d{2})";
        // Обрабатываем остальные данные
        Pattern otherPattern = Pattern.compile(otherRegex);
        Matcher otherMatcher = otherPattern.matcher(searchRequest);

        while (otherMatcher.find()) {
            if (otherMatcher.group("birthdate") != null) {
                String birthdateStr = otherMatcher.group("birthdate");
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
                LocalDate birthDate = LocalDate.parse(birthdateStr, formatter);
                for (Student student : students) {
                    student.setBirthDate(birthDate);
                }
            }
            if (otherMatcher.group("phone") != null) {
                String phone = otherMatcher.group("phone");
                for (Student student : students) {
                    student.setPhone(phone);
                }
            }
            if (otherMatcher.group("email") != null) {
                String email = otherMatcher.group("email");
                for (Student student : students) {
                    student.setEmail(email);
                }
            }
            if (otherMatcher.group("snils") != null) {
                String snils = otherMatcher.group("snils");
                for (Student student : students) {
                    student.setSnils(snils);
                }
            }
        }

        return students;
    }
}