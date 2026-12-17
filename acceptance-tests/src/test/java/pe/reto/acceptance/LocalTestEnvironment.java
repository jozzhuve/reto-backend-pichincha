package pe.reto.acceptance;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import pe.reto.common.JwtTokens;
import pe.reto.experience.ExperienceApplication;
import pe.reto.support.SupportApplication;
import reactor.netty.DisposableServer;

/** Boots both actual APIs, an isolated H2 database and a local GoREST double for acceptance and load tests. */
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

    /** Creates an isolated environment with genuine HTTP communication and JWT validation. */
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

    /** Starts support with an ephemeral in-memory H2 database and a random internal signing key. */
    private ConfigurableApplicationContext startSupport() {
        return new SpringApplicationBuilder(SupportApplication.class).run(
                "--spring.config.name=support", "--server.port=0", "--server.address=127.0.0.1",
                "--app.jwt.secret=" + supportKey, "--spring.r2dbc.username=sa", "--spring.r2dbc.password=",
                "--spring.r2dbc.url=r2dbc:h2:mem:///acceptance-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    /** Starts experience with the real support and controlled GoREST destinations. */
    private ConfigurableApplicationContext startExperience(String supportUrl) {
        return new SpringApplicationBuilder(ExperienceApplication.class).run(
                "--spring.config.name=experience", "--server.port=0", "--server.address=127.0.0.1",
                "--app.jwt.secret=" + experienceKey, "--app.support.secret=" + supportKey,
                "--app.support.url=" + supportUrl, "--app.gorest-url=" + LOOPBACK + directory.port() + "/public/v2",
                "--app.login.username=" + ACTOR, "--app.login.password=" + password, "--app.dependency-timeout=2s");
    }

    /** Returns the public API URL. */
    public String experienceUrl() {
        return url(experience);
    }

    /** Returns the support API URL. */
    public String supportUrl() {
        return url(support);
    }

    /** Returns the generated test account name. */
    public String username() {
        return ACTOR;
    }

    /** Returns the ephemeral demonstration account password. */
    public String password() {
        return password;
    }

    /** Creates an experience token for load scenarios without measuring login overhead. */
    public String loadToken() {
        return new JwtTokens(experienceKey, ISSUER).issue(ACTOR, "experience", Duration.ofMinutes(30));
    }

    /** Creates a separate actor token for ownership and audit tests. */
    public String otherActorToken() {
        return new JwtTokens(experienceKey, ISSUER).issue("other-actor", "experience", Duration.ofMinutes(5));
    }

    /** Creates a correctly signed token with a deliberately wrong audience. */
    public String wrongAudienceToken() {
        return new JwtTokens(experienceKey, ISSUER).issue(ACTOR, "support", Duration.ofMinutes(5));
    }

    /** Extracts the actual HTTP port assigned by Spring Boot. */
    private String url(ConfigurableApplicationContext context) {
        return LOOPBACK + context.getEnvironment().getRequiredProperty("local.server.port");
    }

    /** Generates signing material exclusively in memory. */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /** Closes all HTTP servers and database connections in reverse dependency order. */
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
