package adm.reestr.enums;

import adm.reestr.model.View;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonView;

@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum ContractStudentStatus {
    AWAITING_PAYMENT("Ожидаем оплату"),
    PENDING_ENROLLMENT("Ждет зачисления"),
    DOCUMENT_PREPARATION("Формирование документов"),
    ENROLLED("Зачислен"),
    EDUCATION_COMPLETED("Обучение окончено"),
    DOCUMENT_SUBMISSION_REQUIRED("Требуется отправка док-та об образовании"),
    SERVICE_COMPLETED("Услуга завершена"),
    EXPELLED("Отчислен");

    private final String displayName;

    ContractStudentStatus(String displayName) {
        this.displayName = displayName;
    }

    // ЯВНО объявляем свойства, которые попадут в JSON
    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class})
    @JsonProperty("code")
    public String getCode() { return name(); }

    @JsonView({View.ContractView.class, View.StudentView.class, View.ContractStudentView.class})
    @JsonProperty("displayName")
    public String getDisplayName() { return displayName; }

    // Обратная десериализация из объекта {"code":"..."} (label можно игнорировать)
    @JsonCreator
    public static ContractStudentStatus fromJson(
            @JsonProperty("code") String code,
            @JsonProperty("displayName") String ignored // на случай если придёт
    ) {
        return ContractStudentStatus.valueOf(code);
    }
}
