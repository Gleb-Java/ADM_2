package adm.reestr.model.userModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "password_action_tokens",
        indexes = {
                @Index(name = "ix_pat_student", columnList = "student_id"),
                @Index(name = "ix_pat_expires", columnList = "expires_at")
        })
@Getter
@Setter
public class ActionToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", columnDefinition = "BINARY(16)", nullable = false)
    private UUID studentId;

    @Column(name = "token_hash", length = 64, nullable = false, unique = true)
    private String tokenHash; // hex(SHA-256(rawToken))

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Transient
    public boolean isActive() {
        return usedAt == null
                && LocalDateTime.now().isBefore(expiresAt);
    }
    public boolean isExpired() { return LocalDateTime.now().isAfter(expiresAt); }
    public boolean isUsed()    { return usedAt != null; }
}
