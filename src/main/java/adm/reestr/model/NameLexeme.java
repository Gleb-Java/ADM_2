package adm.reestr.model;

import adm.reestr.enums.NameLexemeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "name_lexeme",
        uniqueConstraints = @UniqueConstraint(name = "ux_name_lexeme_type_norm",
                                              columnNames = {"type","value_norm"}))
@Getter
@Setter
public class NameLexeme {

    @PrePersist
    @PreUpdate
    private void preSave() {
        if (value != null) {
            value = value.trim().replaceAll("\\s+"," "); // схлопнуть пробелы внутри
            valueNorm = normalize(value);
        }
    }

    private static String normalize(String s) {
        return s == null ? null
                : s.toLowerCase(new java.util.Locale("ru"))
                .replace('ё','е')
                .trim()
                .replaceAll("\\s+"," ");
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private NameLexemeType type;

    @NotBlank
    @Pattern(regexp = "^[\\p{L}][\\p{L} \\-]*$")
    @Column(name = "value", nullable = false, length = 128)
    private String value;

    @Column(name = "value_norm", nullable = false, length = 128)
    private String valueNorm;

}
