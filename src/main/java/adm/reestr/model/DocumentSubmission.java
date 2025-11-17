package adm.reestr.model;

import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.DocumentType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@Table(name = "document_submissions")
public class DocumentSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = true)
    private Student student;

    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    @Enumerated(EnumType.STRING)
    private DocumentType type;

    @Lob
    private String comment;    // если файлов нет

    @OneToOne
    @JoinColumn(name = "contract_student_id")
    private ContractStudent contractStudent;

    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    @OneToMany(
            mappedBy = "submission")
    private List<DocumentFile> files = new ArrayList<>();

}
