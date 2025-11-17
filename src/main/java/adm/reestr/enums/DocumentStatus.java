package adm.reestr.enums;

import lombok.Getter;

@Getter
public enum DocumentStatus {
    PENDING_REVIEW("Ожидает проверки"),
    APPROVED("Одобрен"),
    REJECTED("Отклонён");

    private final String displayName;

    DocumentStatus(String displayName) {
        this.displayName = displayName;
    }

}