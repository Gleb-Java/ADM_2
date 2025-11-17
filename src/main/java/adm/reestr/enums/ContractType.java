package adm.reestr.enums;

import adm.reestr.model.View;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.JsonNode;

@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum ContractType {
    LI("Нужно убрать"),
    LD("ЛД"),
    UI("ЮИ");

    private final String displayName;

    ContractType(String displayName) {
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

    // Обратная десериализация из {"code":"..."} (displayName можно игнорировать)
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ContractType fromJson(JsonNode node) {
        if (node == null || node.isNull()) return null;

        // "PASS_FAIL" / "NUMERIC"
        if (node.isTextual()) {
            String txt = node.asText();
            for (ContractType t : values()) {
                if (t.name().equalsIgnoreCase(txt) || t.displayName.equalsIgnoreCase(txt)) return t;
            }
        }

        // { "code": "...", "displayName": "..." }
        if (node.isObject()) {
            JsonNode code = node.get("code");
            if (code != null && code.isTextual()) return ContractType.valueOf(code.asText());

            JsonNode label = node.get("displayName");
            if (label != null && label.isTextual()) {
                String lbl = label.asText();
                for (ContractType t : values()) if (t.displayName.equalsIgnoreCase(lbl)) return t;
            }
        }

        throw new IllegalArgumentException("Unknown ContractType: " + node.toString());
    }
}
