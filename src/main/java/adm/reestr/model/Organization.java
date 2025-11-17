package adm.reestr.model;

import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.GenerationType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "organizations")
public class Organization {

    @Id
    @JsonView({View.StudentView.class,View.ContractView.class})
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @JsonView({View.StudentView.class,View.ContractView.class,View.ContractStudentView.class})
    @Column(name = "inn", unique = true)
    private String inn;

    @JsonView({View.StudentView.class,View.ContractView.class,View.ContractStudentView.class})
    @Column(name = "name")
    private String name;

    @JsonView({View.StudentView.class,View.ContractView.class})
    @Column(name = "address")
    private String address;

    @OneToMany(mappedBy = "organization")
    // Связь один ко многим с контрактами
    private List<Contract> contracts = new ArrayList<>(); // Список контрактов, связанных с этой организацией

    public void setContracts(List<Contract> contracts) {
        this.contracts = contracts = new ArrayList<>();
    }

    @Override
    public String toString() {
        return "Organization{" +
                "id=" + id +
                ", inn='" + inn + '\'' +
                ", name='" + name + '\'' +
                ", address='" + address + '\'' +
                '}';
    }
}

