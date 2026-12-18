package pe.reto.experience;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.reto.common.ApiException;
import pe.reto.common.JwtTokens;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Endpoint de autenticación de demostración; en producción se utilizaría un proveedor de identidad externo.
 */
@RestController
@RequestMapping("/auth")
public final class AuthController {
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final int MAX_USERNAME_LENGTH = 200;
    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private final JwtTokens tokens;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String username;
    private final String hash;

    /**
     * Inicializa la cuenta de demostración con credenciales externas y conserva solo su hash.
     */
    public AuthController(@Value("${app.jwt.secret}") String key, @Value("${app.jwt.issuer}") String issuer,
                          @Value("${app.login.username}") String username, @Value("${app.login.password}") String password) {
        if (username.isBlank() || username.length() > MAX_USERNAME_LENGTH || !validPasswordLength(password)) {
            throw new IllegalArgumentException("Configura una cuenta de demostración válida y una contraseña de 12 a 72 bytes.");
        }
        this.tokens = new JwtTokens(key, issuer);
        this.username = username;
        this.hash = encoder.encode(password);
    }

    /**
     * Credenciales que se suministran únicamente al endpoint de autenticación.
     */
    public record Login(@NotBlank @Size(max = MAX_USERNAME_LENGTH) String username,
                        @NotBlank @Size(max = MAX_PASSWORD_BYTES) String password) {
    }

    /**
     * Respuesta con un token Bearer de corta duración.
     */
    public record Token(String accessToken, String tokenType, long expiresIn) {
    }

    /**
     * Ejecuta la verificación BCrypt fuera del bucle de eventos de Netty por su costo de CPU.
     */
    @PostMapping("/token")
    public Mono<Token> login(@Valid @RequestBody Login body) {
        return Mono.fromCallable(() -> authenticate(body)).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * Verifica las credenciales y emite un token exclusivo de Experiencia.
     */
    private Token authenticate(Login body) {
        boolean passwordMatches = validPasswordLength(body.password()) && encoder.matches(body.password(), hash);
        if (!passwordMatches || !username.equals(body.username())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Credenciales inválidas.");
        }
        return new Token(tokens.issue(username, "experience", TOKEN_TTL), "Bearer", TOKEN_TTL.toSeconds());
    }

    /**
     * Valida el límite de bytes de BCrypt, incluidos los caracteres multibyte.
     */
    private boolean validPasswordLength(String value) {
        int bytes = value.getBytes(StandardCharsets.UTF_8).length;
        return bytes >= MIN_PASSWORD_LENGTH && bytes <= MAX_PASSWORD_BYTES;
    }
}
