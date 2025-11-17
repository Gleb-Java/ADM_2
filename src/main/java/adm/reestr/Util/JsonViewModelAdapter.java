package adm.reestr.Util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class JsonViewModelAdapter {

    private final ObjectMapper mapper;

    public Map<String, Object> toViewMap(Object value, Class<?> jsonView) {
        try {
            ObjectWriter w = mapper.writerWithView(jsonView);
            byte[] bytes = w.writeValueAsBytes(value);
            // читаем обратно как Map (все вложенности сохранятся как Map/List)
            return mapper.readValue(bytes, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to build view map", e);
        }
    }
}