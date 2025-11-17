package adm.reestr.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "email_templates",
        uniqueConstraints = @UniqueConstraint(columnNames = {"template_name"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmailTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ключ, по которому ищем шаблон */
    @Column(name="template_name", nullable=false, length=100)
    private String templateName;

    /** Тема письма с плейсхолдерами ${...} */
    @Column(name="subject", length=255, nullable=false)
    private String subject;

    /** HTML-тело письма с плейсхолдерами ${...} */
    @Lob
    @Column(name = "body_html", nullable = false, columnDefinition = "LONGTEXT")
    private String bodyHtml;
}
