package adm.reestr.enums;

import adm.reestr.model.View;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.JsonNode;


@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum FinalDocumentType {
    WORKER_PROFESSION_CERTIFICATE("Свидетельство о профессии рабочего (должности служащего)"),
    ADVANCED_TRAINING_CERTIFICATE("Удостоверение о повышении квалификации"),
    PROFESSIONAL_RETRAINING_DIPLOMA("Диплом о профессиональной переподготовке");

    private final String displayName;

    FinalDocumentType(String displayName) {
        this.displayName = displayName;
    }

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class, View.CourseView.class})
    @JsonProperty("code")
    public String getCode() {
        return name();
    }

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class, View.CourseView.class})
    @JsonProperty("displayName")
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static FinalDocumentType fromJson(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }

        if (node.isTextual()) {
            String text = node.asText();
            for (FinalDocumentType type : FinalDocumentType.values()) {
                if (type.name().equalsIgnoreCase(text) || type.displayName.equalsIgnoreCase(text)) {
                    return type;
                }
            }
        }

        if (node.isObject()) {
            JsonNode code = node.get("code");
            if (code != null && code.isTextual()) {
                return FinalDocumentType.valueOf(code.asText());
            }

            JsonNode dn = node.get("displayName");
            if (dn != null && dn.isTextual()) {
                String text = dn.asText();
                for (FinalDocumentType type : FinalDocumentType.values()) {
                    if (type.name().equalsIgnoreCase(text) || type.displayName.equalsIgnoreCase(text)) {
                        return type;
                    }
                }
            }
        }

        throw new IllegalArgumentException("Unknown ProfessionalDocumentType: " + node.toString());
    }
}
