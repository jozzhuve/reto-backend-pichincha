package pe.reto.experience;

import org.junit.jupiter.api.Test;
import pe.reto.common.ApiException;
import reactor.test.StepVerifier;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Comprueba las restricciones de configuración y autenticación de la cuenta de demostración.
 */
class AuthControllerTest {
    private static final String KEY = key();
    private static final String ISSUER = "test-issuer";
    private static final String USER = "tester";
    private static final String PASSWORD = UUID.randomUUID().toString();

    /**
     * Rechaza cuentas inválidas y contraseñas que incumplen la longitud en bytes.
     */
    @Test
    void rejectsInvalidConfiguration() {
        assertThatThrownBy(() -> new AuthController(KEY, ISSUER, " ", PASSWORD))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuthController(KEY, ISSUER, "u".repeat(201), PASSWORD))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuthController(KEY, ISSUER, USER, "short"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuthController(KEY, ISSUER, USER, "é".repeat(37)))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Rechaza otro solicitante incluso cuando presenta la contraseña correcta.
     */
    @Test
    void rejectsWrongUsername() {
        AuthController controller = new AuthController(KEY, ISSUER, USER, PASSWORD);
        StepVerifier.create(controller.login(new AuthController.Login("other", PASSWORD)))
            .expectErrorSatisfies(error -> {
                assertThat(error).isInstanceOf(ApiException.class);
                assertThat(((ApiException) error).code()).isEqualTo("INVALID_CREDENTIALS");
            }).verify();
    }

    /**
     * Genera material de firma efímero sin claves embebidas en las pruebas.
     */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
