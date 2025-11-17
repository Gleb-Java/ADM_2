package adm.reestr.enums;

public enum DocumentType {
    POWER_OF_ATTORNEY("Доверенность"),
    APPLICATION("Заявление"),
    PASSPORT_2_3("Паспорт 2-3"),
    REGISTRATION("Прописка"),
    SNILS("СНИЛС"),
    EDUCATION_CERTIFICATE("Документ об основном образовании"),
    NAME_CHANGE_DOCUMENT("Документ о смене фамилии"),
    PRACTICE("Практика"),
    PRACTICE_CONTRACT("Договор по практике"),
    CHARACTERISTIC("Характеристика"),
    INDIVIDUAL_ASSIGNMENT("Индивидуальное задание"),
    OTHER("Иной документ");

    private final String displayName;

    DocumentType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

