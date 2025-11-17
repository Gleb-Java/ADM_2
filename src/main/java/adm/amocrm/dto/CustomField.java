package adm.amocrm.dto;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class CustomField {
    private Long id;
    private String name;
    private String type;
    private Map<String,String> values = new HashMap<>();

    public CustomField() {}

    public CustomField(Long id, String name, String type, Map<String, String> values) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.values = values;
    }

    public CustomField(Long id, String name, String type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }
}
