package pe.reto.acceptance;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import pe.reto.common.JwtTokens;
import pe.reto.experience.ExperienceApplication;
import pe.reto.support.SupportApplication;
import reactor.netty.DisposableServer;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

/**
 * Inicia ambas APIs, una base H2 aislada y un simulador de GoREST para las pruebas funcionales y de carga.
 */
public final class LocalTestEnvironment implements AutoCloseable {
    private static final String LOOPBACK = "http://127.0.0.1:";
    private static final String ACTOR = "acceptance-actor";
    private static final String ISSUER = "pichincha-demo";
    private final String experienceKey = key();
    private final String supportKey = key();
    private final String password = UUID.randomUUID().toString();
    private final DisposableServer directory;
    private final ConfigurableApplicationContext support;
    private final ConfigurableApplicationContext experience;

    /**
     * Crea un entorno aislado con comunicación HTTP y validación JWT reales.
     */
    public LocalTestEnvironment() {
        directory = GoRestFixture.start();
        ConfigurableApplicationContext supportContext = null;
        try {
            supportContext = startSupport();
            experience = startExperience(url(supportContext));
            support = supportContext;
        } catch (RuntimeException error) {
            if (supportContext != null) {
                supportContext.close();
            }
            directory.disposeNow();
            throw error;
        }
    }

    /**
     * Inicia Soporte con una base H2 efímera en memoria y una clave de firma interna aleatoria.
     */
    private ConfigurableApplicationContext startSupport() {
        return new SpringApplicationBuilder(SupportApplication.class).registerShutdownHook(false).run(
            "--spring.config.name=support", "--server.port=0", "--server.address=127.0.0.1",
            "--server.shutdown=immediate",
            "--app.jwt.secret=" + supportKey, "--spring.r2dbc.username=sa", "--spring.r2dbc.password=",
            "--spring.r2dbc.url=r2dbc:h2:mem:///acceptance-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    /**
     * Inicia Experiencia con Soporte real y un destino de GoREST controlado.
     */
    private ConfigurableApplicationContext startExperience(String supportUrl) {
        return new SpringApplicationBuilder(ExperienceApplication.class).registerShutdownHook(false).run(
            "--spring.config.name=experience", "--server.port=0", "--server.address=127.0.0.1",
            "--server.shutdown=immediate",
            "--app.jwt.secret=" + experienceKey, "--app.support.secret=" + supportKey,
            "--app.support.url=" + supportUrl, "--app.gorest-url=" + LOOPBACK + directory.port() + "/public/v2",
            "--app.login.username=" + ACTOR, "--app.login.password=" + password, "--app.dependency-timeout=2s");
    }

    /**
     * Devuelve la URL de la API pública.
     */
    public String experienceUrl() {
        return url(experience);
    }

    /**
     * Devuelve la URL de la API de Soporte.
     */
    public String supportUrl() {
        return url(support);
    }

    /**
     * Devuelve el nombre de la cuenta de prueba generada.
     */
    public String username() {
        return ACTOR;
    }

    /**
     * Devuelve la contraseña efímera de la cuenta de demostración.
     */
    public String password() {
        return password;
    }

    /**
     * Crea un token de Experiencia para las pruebas de carga sin medir el costo de autenticación.
     */
    public String loadToken() {
        return new JwtTokens(experienceKey, ISSUER).issue(ACTOR, "experience", Duration.ofMinutes(30));
    }

    /**
     * Crea un token de otro solicitante para las pruebas de titularidad y auditoría.
     */
    public String otherActorToken() {
        return new JwtTokens(experienceKey, ISSUER).issue("other-actor", "experience", Duration.ofMinutes(5));
    }

    /**
     * Crea un token con firma válida y una audiencia intencionalmente incorrecta.
     */
    public String wrongAudienceToken() {
        return new JwtTokens(experienceKey, ISSUER).issue(ACTOR, "support", Duration.ofMinutes(5));
    }

    /**
     * Obtiene el puerto HTTP asignado por Spring Boot.
     */
    private String url(ConfigurableApplicationContext context) {
        return LOOPBACK + context.getEnvironment().getRequiredProperty("local.server.port");
    }

    /**
     * Genera el material de firma exclusivamente en memoria.
     */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * Cierra los servidores HTTP y las conexiones a la base de datos en orden inverso de dependencia.
     */
    @Override
    public void close() {
        try {
            experience.close();
        } finally {
            try {
                support.close();
            } finally {
                directory.disposeNow();
            }
        }
    }
}
