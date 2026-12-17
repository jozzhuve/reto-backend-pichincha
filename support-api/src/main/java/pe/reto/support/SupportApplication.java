package pe.reto.support;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Independent reactive support application and sole database owner. */
@SpringBootApplication(scanBasePackages = {"pe.reto.support", "pe.reto.common"})
public class SupportApplication {
    /** Starts support with its own configuration file. */
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(SupportApplication.class);
        app.setDefaultProperties(Map.of("spring.config.name", "support"));
        app.run(args);
    }
}
