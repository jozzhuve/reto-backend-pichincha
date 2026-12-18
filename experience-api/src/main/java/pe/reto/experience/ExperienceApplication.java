package pe.reto.experience;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Map;

/**
 * Aplicación reactiva pública de Experiencia, sin base de datos propia.
 */
@SpringBootApplication(scanBasePackages = {"pe.reto.experience", "pe.reto.common"},
    excludeName = "org.springframework.boot.autoconfigure.r2dbc.R2dbcAutoConfiguration")
// Spring instancia esta configuración; no es una clase de utilidad estática.
@SuppressWarnings("PMD.UseUtilityClass")
public class ExperienceApplication {
    /**
     * Inicia la API pública con su configuración específica.
     */
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ExperienceApplication.class);
        app.setDefaultProperties(Map.of("spring.config.name", "experience"));
        app.run(args);
    }
}
