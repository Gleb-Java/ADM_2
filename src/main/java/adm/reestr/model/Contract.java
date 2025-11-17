package adm.reestr.model;

import adm.reestr.Util.PaddedNumberConverter;
import adm.reestr.enums.ContractType;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.ContactPaymentStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Setter
@Getter
@Entity
@Table(
        name = "contracts",
        uniqueConstraints = @UniqueConstraint(
                name = "ux_contracts_type_number",
                columnNames = {"type", "number"}
        )
)
public class Contract {

    @Id
    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class})
    @Column(name = "contract_date")
    private LocalDate contractDate;

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class})
    @Temporal(TemporalType.TIMESTAMP)                 // <-- важно для JPA
    @Column(name = "created_at", updatable = false)
    private Date createdAt;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "number", length = 5)
    private String number;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    private ContractType type;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "paymentStatus")
    @Enumerated(EnumType.STRING)
    private ContactPaymentStatus paymentStatus;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "pricePerStudent")
    private BigDecimal pricePerStudent;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "total_price")
    private BigDecimal totalPrice;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "debt")
    private BigDecimal debt;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "start_date_of_training")
    private LocalDate startDateOfTraining;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @Column(name = "graduation_date")
    private LocalDate graduationDate;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private ContactPaymentStatus status;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "lpr_name")
    private String lprName;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @Column(name = "lpr_phone")
    private String lprPhone;

    @JsonView({View.ContractView.class,View.ContractStudentView.class})
    @Column(name = "track_number")
    private String trackNumber;

    @JsonView({View.ContractView.class,View.ContractView.class})
    @Column(name = "dispatch_date")
    private LocalDate dispatchDate;

    @JsonView({View.ContractView.class,View.StudentView.class})
    @ManyToOne // Связь многие к одному с менеджером
    @JoinColumn(name = "manager_id") // Указываем внешний ключ
    private Manager manager;

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @ManyToOne // Связь многие к одному с курсом
    @JoinColumn(name = "course_id")
    private Course course; // Один курс для контракта

    @JsonView({View.ContractView.class,View.StudentView.class,View.ContractStudentView.class})
    @ManyToOne // Связь многие   к одному с организацией
    @JoinColumn(name = "organization_id",nullable = true) // Внешний ключ для организации
    private Organization organization; // Одна организация для контракта

    @JsonView(View.ContractView.class)
    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ContractStudent> contractStudents = new ArrayList<>();

    @JsonView(View.ContractView.class)
    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Payment> payments = new ArrayList<>();

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class})
    @Column(name = "is_edo_sbis")
    private Boolean edoSbis; // true, если договор заключен в ЭДО/СБИС (чекбокс)

    @JsonFormat(pattern = "yyyy-MM-dd")
    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class})
    @Column(name = "signed_date")
    private LocalDate signedDate; // дата заключения в ЭДО/СБИС



    public void addContractStudent(ContractStudent cs) {
        this.contractStudents.add(cs);
        cs.setContract(this);
    }

    public void removeContractStudent(ContractStudent cs) {
        contractStudents.remove(cs);
        cs.setContract(null);
    }

    @Override
    public String toString() {
        return "Contract{" +
                "id=" + id +
                ", number='" + number + '\'' +
                ", type='" + type + '\'' +
                ", paymentStatus=" + paymentStatus +
                ", contractStudents=" + contractStudents +
                ", lprPhone='" + lprPhone + '\'' +
                ", lprName='" + lprName + '\'' +
                ", status='" + status + '\'' +
                ", graduationDate=" + graduationDate +
                ", startDateOfTraining=" + startDateOfTraining +
                ", debt=" + debt +
                '}';
    }
}

// Constructor, equals, hashCode, toString can

