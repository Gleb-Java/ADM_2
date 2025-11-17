package adm.reestr.controller;

import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.model.Student;
import adm.reestr.model.View;
import adm.reestr.services.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final StudentService studentService;

    @GetMapping("/get")
    @JsonView(View.StudentView.class)
    public Student getProfile(@AuthenticationPrincipal User user) {
        return studentService.findByLogin(user.getUsername());
    }

}