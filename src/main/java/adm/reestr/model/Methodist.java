package adm.reestr.model;

import adm.reestr.model.userModel.User;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "methodists")
@Getter
@Setter
@DiscriminatorValue("methodists")  // 👈
public class Methodist extends User {

    @Column(name = "name")
    private String name;

}
