package pl.lodz.p.io.backend.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CommonDi {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

}
