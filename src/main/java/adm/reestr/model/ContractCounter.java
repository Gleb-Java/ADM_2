package adm.reestr.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "contract_counters")
@Getter @Setter
public class ContractCounter {

    @Id
    @Column(name = "counter_type", nullable = false, length = 64)
    private String type;

    @Column(name = "seq_value", nullable = false)
    private Long seqValue = 0L;
}