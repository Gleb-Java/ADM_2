package adm.reestr.model;

import adm.reestr.enums.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications",
        indexes = {
                @Index(name="ix_notif_status_next", columnList = "status,next_attempt_at"),
                @Index(name="ix_notif_recipient",    columnList = "recipient_id")
        })
@Getter
@Setter
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ключ шаблона, напр. "password_setup" */
    @Column(name="template_key", nullable=false, length=100)
    private String templateKey;

    /** Получатель (субъект) – UUID студента */
    @Column(name="recipient_id", columnDefinition="BINARY(16)", nullable=false)
    private UUID recipientId;

    /** Куда слать e-mail */
    @Column(name="to_email", nullable=false, length=320)
    private String toEmail;

    /** Переменные для рендеринга шаблона в JSON */
    @Lob
    @Column(name="variables_json", nullable=false)
    private String variablesJson;

    /** Текущее состояние задания */
    @Enumerated(EnumType.STRING)
    @Column(name="status", nullable=false, length=16)
    private NotificationStatus status = NotificationStatus.PENDING;

    /** Сколько раз пытались отправить */
    @Column(name="attempts", nullable=false)
    private int attempts = 0;

    /** Когда можно попытаться снова (для ретраев) */
    @Column(name="next_attempt_at")
    private LocalDateTime nextAttemptAt;

    /** Время фактической отправки */
    @Column(name="sent_at")
    private LocalDateTime sentAt;

    /** Короткое описание ошибки последней попытки */
    @Column(name="error", length=1000)
    private String error;

    @CreationTimestamp
    @Column(name="created_at", updatable=false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name="updated_at")
    private LocalDateTime updatedAt;
}
