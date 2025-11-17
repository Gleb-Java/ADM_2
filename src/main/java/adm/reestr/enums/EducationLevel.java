package adm.reestr.enums;

import adm.reestr.model.View;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.JsonNode;

@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum EducationLevel {
    NONE("Отсутствует"),
    NO_EDUCATION_FOR_COURSE("Образование не предоставлено (для курсов ПО)"),
    BASIC_GENERAL_CERTIFICATE("Аттестат об основном общем образовании"),
    SECONDARY_COMPLETE_GENERAL_CERTIFICATE("Аттестат о среднем (полном) общем образовании"),
    SECONDARY_EDUCATION_CERTIFICATE("Аттестат о среднем образовании"),
    PROFESSIONAL_CERTIFICATE("Аттестат по профессии"),
    INCOMPLETE_GENERAL_CERTIFICATE("Свидетельство о неполном общем образовании"),
    SPO_CERTIFICATE("Справка о прохождении СПО"),
    HIGHER_EDUCATION_CERTIFICATE("Справка оп прохождении ВО"),
    PRIMARY_DIPLOMA("Диплом о начальном образовании"),
    SECONDARY_SPECIAL_DIPLOMA("Диплом о средне – специальном образовании"),
    HIGHER_EDUCATION_DIPLOMA("Диплом о высшем образовании");

    private final String displayName;

    EducationLevel(String displayName) {
        this.displayName = displayName;
    }

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class,View.CourseView.class})
    @JsonProperty("code")
    public String getCode() {
        return name();
    }

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class,View.CourseView.class})
    @JsonProperty("displayName")
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static EducationLevel fromJson(JsonNode node) {
        if (node == null || node.isNull()){
            return null;
        }

        if (node.isTextual()){
            String text = node.asText();
            for (EducationLevel status : EducationLevel.values()) {
                if(status.name().equalsIgnoreCase(text) || status.displayName.equalsIgnoreCase(text)){
                    return status;
                }
            }
        }

        if (node.isObject()) {
            JsonNode code = node.get("code");
            if (code != null && code.isTextual()) {
                return EducationLevel.valueOf(code.asText());
            }

            JsonNode displayName = node.get("displayName");
            if (displayName != null && displayName.isTextual()) {
                String text = displayName.asText();
                for (EducationLevel status : EducationLevel.values()) {
                    if (status.name().equalsIgnoreCase(text)){
                        return status;
                    }
                }
            }
        }

        throw new IllegalArgumentException("Unknown EducationLevel: " + node.toString());
    }
}
