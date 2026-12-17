package pe.reto.common;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Verifies the real reactive security chain, required JWT claims and audience isolation. */
@SpringBootTest(classes = SecurityConfigTest.Fixture.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class SecurityConfigTest {
    private static final String KEY = key();
    private static final String ISSUER = "test-issuer";
    private static final String PATH = "/secured";

    @Autowired
    private WebTestClient client;

    /** Injects stable ephemeral credentials for this test context. */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> KEY);
        registry.add("app.jwt.issuer", () -> ISSUER);
        registry.add("app.jwt.audience", () -> "experience");
    }

    /** Requires a valid bearer token, correct service audience and valid expiration. */
    @Test
    void protectsRoutes() {
        JwtTokens tokens = new JwtTokens(KEY, ISSUER);
        client.get().uri(PATH).exchange().expectStatus().isUnauthorized();
        client.get().uri(PATH).headers(headers -> headers.setBearerAuth(tokens.issue("actor", "support", Duration.ofMinutes(1))))
                .exchange().expectStatus().isUnauthorized();
        client.get().uri(PATH).headers(headers -> headers.setBearerAuth(expiredToken()))
                .exchange().expectStatus().isUnauthorized();
        client.get().uri(PATH).headers(headers -> headers.setBearerAuth(tokens.issue("actor", "experience", Duration.ofMinutes(1))))
                .exchange().expectStatus().isOk();
    }

    /** Signs an expired token whose issuance predates its expiration. */
    private String expiredToken() {
        Instant expired = Instant.now().minus(Duration.ofMinutes(5));
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(ISSUER).subject("actor").audience(List.of("experience"))
                .issuedAt(expired.minus(Duration.ofMinutes(5))).expiresAt(expired).claim("scope", "experience").build();
        var key = new SecretKeySpec(Base64.getDecoder().decode(KEY), "HmacSHA256");
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    /** Creates an unpredictable signing key for the test process. */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    /** Minimal Spring Boot configuration that imports only the security component under test. */
    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({SecurityConfig.class, Probe.class})
    static class Fixture { }

    /** Protected probe endpoint used to exercise the actual filter chain. */
    @RestController
    static class Probe {
        /** Returns a constant only after authentication succeeds. */
        @GetMapping(PATH)
        String secured() {
            return "ok";
        }
    }
}
