package adm.reestr.model;

import adm.reestr.enums.GradingType;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Entity
@Table(name = "courses_discipline")
@JsonIdentityInfo(generator = ObjectIdGenerators.PropertyGenerator.class, property = "id")
public class CourseDiscipline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonView({View.CourseView.class,View.CourseDisciplineView.class})
    @Column(name = "id")
    private Long id;

    @JsonView(View.CourseView.class)
    @Column(name = "discipline_name", nullable = false)
    private String disciplineName;

    @JsonView(View.CourseView.class)
    @Column(name = "grade_type")
    @Enumerated(EnumType.STRING)   // <-- КЛЮЧЕВОЕ
    private GradingType gradeType;

    @JsonView(View.CourseView.class)
    @Column(name = "number_of_hours")
    private Integer numberOfHours;

    @ManyToOne // Связь многие к одному с курсом
    @JoinColumn(name = "course_id")
// Внешний ключ для курса
    private Course course; // Один курс для дисциплины

    @Override
    public String toString() {
        return "CourseDiscipline{" +
                "id=" + id +
                ", disciplineName='" + disciplineName + '\'' +
                ", gradeType='" + gradeType + '\'' +
                '}';
    }
}

