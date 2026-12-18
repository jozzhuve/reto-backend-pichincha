package pe.reto.common;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

/** Exercises signature and service-specific claim validation. */
class JwtTokensTest {
    /** Issues a token accepted only by the expected audience and issuer. */
    @Test
    void validatesClaims() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String secret = Base64.getEncoder().encodeToString(bytes);
        JwtTokens tokens = new JwtTokens(secret, "test-issuer");
        var firstKey = tokens.key();
        var secondKey = tokens.key();
        assertThat(firstKey).isNotSameAs(secondKey).isEqualTo(secondKey);
        String jwt = tokens.issue("actor", "experience", Duration.ofMinutes(1));
        var config = new SecurityConfig();
        StepVerifier.create(config.jwtDecoder(secret, "test-issuer", "experience").decode(jwt))
                .assertNext(value -> {
                    assertThat(value.getSubject()).isEqualTo("actor");
                    assertThat(value.getAudience()).containsExactly("experience");
                }).verifyComplete();
        StepVerifier.create(config.jwtDecoder(secret, "test-issuer", "support").decode(jwt))
                .expectError().verify();
        StepVerifier.create(config.jwtDecoder(secret, "different", "experience").decode(jwt))
                .expectError().verify();
        assertThatThrownBy(() -> new JwtTokens("YQ==", "test-issuer")).isInstanceOf(IllegalArgumentException.class);
    }
}
