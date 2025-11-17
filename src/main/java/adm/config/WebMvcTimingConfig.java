package adm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@Slf4j
public class WebMvcTimingConfig implements WebMvcConfigurer {

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (int i = 0; i < converters.size(); i++) {
            HttpMessageConverter<?> c = converters.get(i);
            if (c instanceof MappingJackson2HttpMessageConverter) {
                ObjectMapper om = ((MappingJackson2HttpMessageConverter) c).getObjectMapper();
                converters.set(i, new TimingJacksonConverter(om)); // подменяем на «замеряющий»
                break;
            }
        }
    }

    static class TimingJacksonConverter extends MappingJackson2HttpMessageConverter {
        private static final Logger jacksonTiming = LoggerFactory.getLogger("JacksonTiming");
        public TimingJacksonConverter(ObjectMapper om) { super(om); }

        @Override
        protected void writeInternal(Object object, HttpOutputMessage outputMessage) throws IOException {
            long t = System.nanoTime();
            super.writeInternal(object, outputMessage);
            long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t);
            jacksonTiming.info("JSON serialization took {} ms", ms);
        }
    }
}
