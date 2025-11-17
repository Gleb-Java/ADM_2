package adm.reestr.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payments_transaction_id", columnList = "transaction_id"),
        @Index(name = "idx_payments_payment_number", columnList = "payment_number")
})
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    @JsonView({View.ContractView.class, View.StudentView.class})
    private Long id;

    /**
     * Сумма платежа — используем BigDecimal для денежных операций.
     */
    @Column(name = "amount", precision = 15, scale = 2, nullable = false)
    @JsonView({View.ContractView.class, View.StudentView.class})
    private BigDecimal amount;

    /**
     * Дата/время поступления платежа
     */
    @Column(name = "received_at")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @JsonView({View.ContractView.class, View.StudentView.class})
    private LocalDateTime receivedAt;

    /**
     * Внешний идентификатор транзакции, если есть (например, id из платёжной системы)
     */
    @Column(name = "transaction_id", length = 100)
    @JsonView({View.ContractView.class})
    private String transactionId;

    /**
     * Номер платежа (внутренний / бухгалтерский)
     */
    @Column(name = "payment_number", length = 50)
    @JsonView({View.ContractView.class})
    private String paymentNumber;

    /**
     * Ссылка на контракт — владелец платежа.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Override
    public String toString() {
        return "Payment{" +
                "id=" + id +
                ", amount=" + amount +
                ", receivedAt=" + receivedAt +
                ", transactionId='" + transactionId + '\'' +
                ", paymentNumber='" + paymentNumber + '\'' +
                '}';
    }
}
