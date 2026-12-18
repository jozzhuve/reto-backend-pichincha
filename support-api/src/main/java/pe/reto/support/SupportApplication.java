package pe.reto.support;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Map;

/**
 * Aplicación reactiva independiente de Soporte y única propietaria de la base de datos.
 */
@SpringBootApplication(scanBasePackages = {"pe.reto.support", "pe.reto.common"})
// Spring instancia esta configuración; no es una clase de utilidad estática.
@SuppressWarnings("PMD.UseUtilityClass")
public class SupportApplication {
    /**
     * Inicia Soporte con su propio archivo de configuración.
     */
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(SupportApplication.class);
        app.setDefaultProperties(Map.of("spring.config.name", "support"));
        app.run(args);
    }
}
