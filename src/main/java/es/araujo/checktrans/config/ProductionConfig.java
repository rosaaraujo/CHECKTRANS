package es.araujo.checktrans.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration
@Profile("prod")
public class ProductionConfig {

    private static final List<String> REQUIRED = List.of(
            "spring.datasource.url", "spring.datasource.username", "spring.datasource.password");

    @Bean
    public static BeanFactoryPostProcessor requiredSettings(Environment environment) {
        return beanFactory -> check(environment);
    }

    static void check(Environment environment) {
        List<String> missing = new ArrayList<>();
        for (String property : REQUIRED) {
            String value = environment.getProperty(property);
            if (value == null || value.isBlank()) {
                missing.add(property.toUpperCase().replace('.', '_'));
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Faltan variables de entorno: " + String.join(", ", missing));
        }
    }
}
