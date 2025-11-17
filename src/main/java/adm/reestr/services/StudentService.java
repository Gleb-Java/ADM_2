package adm.reestr.services;

import adm.reestr.repository.StudentRepository;
import adm.reestr.repository.userRepository.RoleRepository;
import adm.reestr.services.userService.UserGenerationService;
import adm.reestr.Util.BeanPropertyUtils;
import adm.reestr.model.Student;
import adm.reestr.specifications.StudentSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserGenerationService userGenerationService;
    private final RoleRepository roleRepository;

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student findByLogin(String login) {
        return studentRepository.findByLogin(login);
    }

    public List<Student> getLatestStudents(int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "id"));
        return studentRepository.findAll(pageable).getContent();
    }

    public void save(Student student) {
        student.setLogin(userGenerationService.generateLogin());
        student.setPassword(userGenerationService.generatePassword());
        student.setRoles(List.of(roleRepository.findByName("STUDENT")));
        studentRepository.save(student);
    }

    public void delete(Student student) {
        studentRepository.delete(student);
    }

    public Student findById(UUID id) {
        return studentRepository.findById(id);
    }

    public Student findBySnils(String snils) {
        return studentRepository.findBySnils(snils);
    }

    public void updateStudent(UUID id, Student student) {
        Student existingStudent = studentRepository.findById(id);
        BeanUtils.copyProperties(student, existingStudent, BeanPropertyUtils.getNullPropertyNames(student));
        studentRepository.save(existingStudent);
    }

    public List<Student> getStudentList(Student student) {
        Specification<Student> studentSpecification = Specification.where(null);

        if (student.getFirstName()!= null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasFirstName(student.getFirstName()));
        }
        if (student.getLastName()!= null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasLastName(student.getLastName()));
        }
        if (student.getPatronymic() != null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasPatronymic(student.getPatronymic()));
        }
        if (student.getBirthDate() != null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasBirthDate(student.getBirthDate()));
        }
        if (student.getPhone() != null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasPhone(student.getPhone()));
        }
        if (student.getEmail() != null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasEmail(student.getEmail()));
        }
        if (student.getSnils() != null) {
            studentSpecification = studentSpecification.and(StudentSpecification.hasSnils(student.getSnils()));
        }
        return studentRepository.findAll(studentSpecification);
    }
}
