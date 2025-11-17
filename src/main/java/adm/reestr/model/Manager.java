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
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

@Setter
@Getter
@Entity
@Table(name = "managers")
@SQLDelete(sql = "UPDATE managers SET deleted = true WHERE id = ?")
public class Manager {

    @Id
    @JsonView({View.ManagerView.class,View.ContractView.class,View.StudentView.class})
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;

    @JsonView({View.ManagerView.class,View.ContractView.class,View.StudentView.class})
    @Column(name = "name")
    private String managerName;

    @JsonView({View.ManagerView.class})
    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;

    @JsonView(View.ManagerView.class)
    @OneToMany(mappedBy = "manager")
    private List<Contract> contracts = new ArrayList<>();

    @Override
    public String toString() {
        return "Manager{" +
                "id=" + id +
                ", managerName='" + managerName + '\'' +
                '}';
    }
}

