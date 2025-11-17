package adm.reestr.enums;

import adm.reestr.model.View;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.JsonNode;

@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum ContactPaymentStatus {
    NONE("Не выбран"),
    FULL_PREPAYMENT("100% предоплата"),
    PARTIAL_30_70("30%/70%"),
    PARTIAL_50_50("50%/50%"),
    FULL_POSTPAYMENT("100% постоплата");

    private final String displayName;

    ContactPaymentStatus(String displayName) {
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
    public static ContactPaymentStatus fromJson(JsonNode node) {
        if (node == null || node.isNull()){
            return null;
        }

        if (node.isTextual()){
            String text = node.asText();
            for (ContactPaymentStatus status : ContactPaymentStatus.values()) {
                if(status.name().equalsIgnoreCase(text) || status.displayName.equalsIgnoreCase(text)){
                    return status;
                }
            }
        }

        if (node.isObject()) {
            JsonNode code = node.get("code");
            if (code != null && code.isTextual()) {
                return ContactPaymentStatus.valueOf(code.asText());
            }

            JsonNode displayName = node.get("displayName");
            if (displayName != null && displayName.isTextual()) {
                String text = displayName.asText();
                for (ContactPaymentStatus status : ContactPaymentStatus.values()) {
                    if (status.name().equalsIgnoreCase(text)){
                        return status;
                    }
                }
            }
        }

        throw new IllegalArgumentException("Unknown ContactPaymentStatus: " + node.toString());
    }

}