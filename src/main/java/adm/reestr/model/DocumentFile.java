package adm.reestr.model;

import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.DocumentStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "document_files")
public class DocumentFile {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "BINARY(16)")
    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    private DocumentSubmission submission;

    @Column(name = "document_name", nullable = false)
    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    private String documentName;

    @JsonView({View.DocumentFileView.class})
    private String extension;

    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    @Enumerated(EnumType.STRING)
    private DocumentStatus documentStatus;

    private LocalDateTime createdAt;

    @Lob
    @JsonView({View.StudentView.class,View.ContractStudentView.class})
    private String comment;

    // ⚠️ временное поле для сырых байтов (НЕ сохраняется в БД)
    @jakarta.persistence.Transient
    private byte[] rawFileBytes;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

}
