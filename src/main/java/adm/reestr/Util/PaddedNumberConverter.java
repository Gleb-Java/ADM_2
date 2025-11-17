package adm.reestr.Util;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class PaddedNumberConverter implements AttributeConverter<Long, String> {

    private static final int WIDTH = 5; // или возьми из настроек/по типу

    @Override
    public String convertToDatabaseColumn(Long attribute) {
        if (attribute == null) return null;
        return String.format("%0" + WIDTH + "d", attribute);
    }

    @Override
    public Long convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) return null;
        return Long.parseLong(dbData);
    }
}
