package adm.reestr.services.userService;

import adm.reestr.repository.StudentRepository;
import adm.reestr.model.Student;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class UserGenerationService {

    private final StudentRepository studentRepository;

    @Autowired
    public UserGenerationService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public String generatePassword() {
        Random random = new Random();
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            password.append(random.nextInt(10)); // Добавляем случайную цифру от 0 до 9
        }
        return password.toString(); // Возвращаем сформированный пароль
    }

    public String generateLogin() {
        Student lastStudent = studentRepository.findTopByOrderByLoginDesc();

        int lastLoginNumber = 156320; // Начальное значение, если логинов еще нет

        if (lastStudent != null) {
            String lastLogin = lastStudent.getLogin(); // Получаем логин последнего студента
            System.out.println(lastLogin);
            if (lastLogin != null) {
                lastLoginNumber = Integer.parseInt(lastLogin); // Если есть последний логин, берем его число
            }
        }

        int nextLoginNumber = lastLoginNumber + 1;
        System.out.println(nextLoginNumber);

        return String.format("%06d", nextLoginNumber);

    }

}
