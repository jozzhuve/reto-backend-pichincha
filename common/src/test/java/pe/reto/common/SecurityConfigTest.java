package pe.reto.common;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

/**
 * Verifica la cadena de seguridad reactiva real, las declaraciones JWT obligatorias y el aislamiento de audiencias.
 */
@SpringBootTest(classes = SecurityConfigTest.Fixture.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "server.shutdown=immediate")
@AutoConfigureWebTestClient
@DirtiesContext
class SecurityConfigTest {
    private static final String KEY = key();
    private static final String ISSUER = "test-issuer";
    private static final String PATH = "/secured";

    @Autowired
    private WebTestClient client;

    /**
     * Inyecta credenciales efímeras estables para este contexto de prueba.
     */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> KEY);
        registry.add("app.jwt.issuer", () -> ISSUER);
        registry.add("app.jwt.audience", () -> "experience");
    }

    /**
     * Exige un token Bearer válido, la audiencia correcta y una expiración vigente.
     */
    @Test
    void protectsRoutes() {
        JwtTokens tokens = new JwtTokens(KEY, ISSUER);
        client.get().uri(PATH).exchange().expectStatus().isUnauthorized().expectBody(Void.class);
        client.get().uri(PATH).headers(headers -> headers.setBearerAuth(tokens.issue("actor", "support", Duration.ofMinutes(1))))
            .exchange().expectStatus().isUnauthorized().expectBody(Void.class);
        client.get().uri(PATH).headers(headers -> headers.setBearerAuth(expiredToken()))
            .exchange().expectStatus().isUnauthorized().expectBody(Void.class);
        client.get().uri(PATH).headers(headers -> headers.setBearerAuth(tokens.issue("actor", "experience", Duration.ofMinutes(1))))
            .exchange().expectStatus().isOk().expectBody(Void.class);
    }

    /**
     * Firma un token vencido cuya emisión es anterior a su expiración.
     */
    private String expiredToken() {
        Instant expired = Instant.now().minus(Duration.ofMinutes(5));
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(ISSUER).subject("actor").audience(List.of("experience"))
            .issuedAt(expired.minus(Duration.ofMinutes(5))).expiresAt(expired).claim("scope", "experience").build();
        var key = new SecretKeySpec(Base64.getDecoder().decode(KEY), "HmacSHA256");
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    /**
     * Crea una clave de firma impredecible para el proceso de pruebas.
     */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /**
     * Configuración mínima de Spring Boot que importa solo el componente de seguridad evaluado.
     */
    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({SecurityConfig.class, Probe.class})
    static class Fixture {
    }

    /**
     * Ruta protegida de prueba para ejercitar la cadena de filtros real.
     */
    @RestController
    static class Probe {
        /**
         * Devuelve un valor fijo únicamente tras una autenticación exitosa.
         */
        @GetMapping(PATH)
        String secured() {
            return "ok";
        }
    }
}
