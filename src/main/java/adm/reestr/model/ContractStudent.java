package adm.reestr.model;


import adm.reestr.enums.EducationLevel;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.ContractStudentStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Setter
@Getter
@Entity
@Table(name = "contract_student")
public class ContractStudent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    private Long id;

    @ManyToOne
    @JoinColumn(name = "contract_id")
    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    private Contract contract;

    @ManyToOne
    @JoinColumn(name = "student_id")
    @JsonView({View.ContractView.class,View.ContractStudentView.class})
    private Student student;

    @Column(name = "status")
    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Enumerated(EnumType.STRING)
    private ContractStudentStatus status;  // Индивидуальный статус студента по контракту

    @Column(name = "comment")
    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    private String comment;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_lastName")
    private String studentLastName;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_firstName")
    private String studentFirstName;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_patronymic")
    private String studentPatronymic;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_address")
    private String studentAddress;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_educationLevel")
    @Enumerated(EnumType.STRING)
    private EducationLevel studentEducationLevel;


    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_position")
    private String studentPosition;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_organization_name")
    private String studentOrganizationName;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "student_organization_inn")
    private String studentOrganizationInn;


    @JsonView(View.ContractStudentView.class)
    @Column(name = "login")
    private String login;

    @JsonView(View.ContractStudentView.class)
    @Column(name = "pass")
    private String pass;

    @JsonView(View.ContractStudentView.class)
    @Column(name = "link")
    private String link;

    @JsonView(View.ContractStudentView.class)
    @ManyToOne
    @JoinColumn(name = "group_id")
    private Group group;

    @JsonView(View.ContractStudentView.class)
    @Column(name = "email")
    private String email;

    @JsonView(View.ContractStudentView.class)
    @Column(name = "phone")
    private String phone;

    @JsonView(View.ContractStudentView.class)
    @Column(name ="final_grade_date")
    private LocalDate finalGradeDate;

    @JsonView(View.ContractStudentView.class)
    @Column(name ="final_grade")
    private String finalGrade;

    @JsonView(View.ContractStudentView.class)
    @Column(name ="documents_approved")
    private Boolean documentsApproved;

    @JsonView({View.ContractStudentView.class,View.StudentView.class})
    @OneToOne(mappedBy = "contractStudent", cascade = CascadeType.ALL, orphanRemoval = true)
    private DocumentSubmission documentSubmission;

    @OneToMany(mappedBy = "contractStudent", cascade = CascadeType.ALL)
    private List<Diploma> diplomas = new ArrayList<>();

    public ContractStudent() {}


}
