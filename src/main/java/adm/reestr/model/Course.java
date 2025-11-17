package adm.reestr.model;



import adm.reestr.enums.FinalDocumentType;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.CourseType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.GenerationType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

@Setter
@Getter
@Entity
@Table(name = "courses")
@SQLDelete(sql = "UPDATE courses SET deleted = true WHERE id = ?")
public class Course {

    @Id
    @JsonView({View.CourseView.class,View.ContractView.class,View.StudentView.class})
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @JsonView({View.CourseView.class,View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "course_name")
    private String courseName;

    @Column(name = "coursr_duration")
    private Integer courseDuration;

    @JsonView({View.CourseView.class,View.StudentView.class})
    @Column(name = "price")
    private Double price;

    @JsonView(View.CourseView.class)
    @Column(name ="abbreviation")
    private String abbreviation;

    @JsonView({View.CourseView.class,View.StudentView.class})
    @Column(name = "number_of_hours")
    private Integer numberOfHours;

    @JsonView({View.CourseView.class,View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "course_type")
    @Enumerated(EnumType.STRING)
    private CourseType courseType;

    @JsonView(View.CourseView.class)
    @Column(name = "category")
    private String category;

    @JsonView({View.CourseView.class})
    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;

    @Enumerated(EnumType.STRING)                  // ⬅ имя enum'а в базе
    @JsonView({View.CourseView.class})
    @Column(name = "final_document_type")
    private FinalDocumentType finalDocumentType;

    @OneToMany(mappedBy = "course")
    private List<Contract> contracts = new ArrayList<>(); // Список контрактов, связанных с этим курсом

    @JsonView(View.CourseView.class)
    @OneToMany(mappedBy = "course",
            cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REFRESH, CascadeType.DETACH})
    private List<CourseDiscipline> courseDisciplines = new ArrayList<>(); // Список дисциплин, связанных с этим курсом

    @Override
    public String toString() {
        return "Course{" +
                "id=" + id +
                ", courseName='" + courseName + '\'' +
                ", price=" + price +
                ", numberOfHours=" + numberOfHours +
                ", courseType=" + courseType +
                '}';
    }
}



