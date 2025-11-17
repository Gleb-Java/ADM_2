package adm.reestr.model;

import adm.reestr.model.userModel.User;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.Gender;
import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Column;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "students")
@Getter
@Setter
@DiscriminatorValue("student")
public class Student extends User {

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "first_name")
    private String firstName;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "last_name")
    private String lastName;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "patronymic")
    private String patronymic;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "email")
    private String email;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "birth_date")
    private LocalDate birthDate;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "phone")
    private String phone;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "gender")
    @Enumerated(EnumType.STRING)  // Сохраняем строковое представление enum
    private Gender gender;


    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "snils", unique = true)
    private String snils;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "address")
    private String address;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "education")
    private String educationLevel;

    @JsonView({View.StudentView.class})
    @OneToMany(mappedBy = "student")
    private List<ContractStudent> contractStudents = new ArrayList<>();// Список контрактов, с которыми связан этот студент

    @JsonView({View.StudentView.class})
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL)
    private List<DocumentSubmission> documents = new ArrayList<>();

    public void addContractStudent(ContractStudent cs) {
        contractStudents.add(cs);
        cs.setStudent(this);
    }

    public void removeContractStudent(ContractStudent cs) {
        contractStudents.remove(cs);
        cs.setStudent(null);
    }

    public void addDocumentSubmission(DocumentSubmission doc) {
        documents.add(doc);
        doc.setStudent(this);
    }

    public void removeDocumentSubmission(DocumentSubmission doc) {
        documents.remove(doc);
        doc.setStudent(null);
    }


}
