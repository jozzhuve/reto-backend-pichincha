package pe.reto.experience;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Public reactive experience application; never owns a database. */
@SpringBootApplication(scanBasePackages = {"pe.reto.experience", "pe.reto.common"},
        excludeName = "org.springframework.boot.autoconfigure.r2dbc.R2dbcAutoConfiguration")
public class ExperienceApplication {
    /** Starts the public API using its dedicated configuration. */
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ExperienceApplication.class);
        app.setDefaultProperties(Map.of("spring.config.name", "experience"));
        app.run(args);
    }
}
