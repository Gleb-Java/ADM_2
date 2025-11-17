package adm.reestr.model;

import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "diplomas")
public class Diploma {

    @Id
    @GeneratedValue
    @JsonView(View.DiplomaView.class)
    @Column(columnDefinition = "BINARY(16)")
    private UUID uuid;

    @JsonView(View.DiplomaView.class)
    @Column(name = "diploma_series")
    String diplomaSeries;

    @JsonView(View.DiplomaView.class)
    @Column(name = "diploma_number")
    String diplomaNumber;

    @JsonView(View.DiplomaView.class)
    @Column(name = "registration_number")
    String registrationNumber;

    @JsonView(View.DiplomaView.class)
    @Column(name = "appendix_series")
    String appendixSeries;

    @JsonView(View.DiplomaView.class)
    @Column(name = "appendix_number")
    String appendixNumber;

    @JsonView(View.DiplomaView.class)
    @Column(name = "issue_date")
    LocalDate issueDate;

    @JsonView(View.DiplomaView.class)
    @Column(name = "track_number")
    String trackNumber;

    @Lob
    @JsonView({View.DiplomaView.class})
    @Column(name = "scan_copy",columnDefinition = "LONGBLOB")
    private byte[] scanCopy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_student_id", nullable = false)
    private ContractStudent contractStudent;

}
