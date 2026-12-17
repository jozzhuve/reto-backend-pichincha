package pe.reto.experience;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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

/** Demonstration identity endpoint; production authentication belongs to an external identity provider. */
@RestController
@RequestMapping("/auth")
public class AuthController {
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final int MAX_USERNAME_LENGTH = 200;
    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private final JwtTokens tokens;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String username;
    private final String hash;

    /** Initializes the demo account from externally supplied credentials; stores only its hash. */
    public AuthController(@Value("${app.jwt.secret}") String key, @Value("${app.jwt.issuer}") String issuer,
                          @Value("${app.login.username}") String username, @Value("${app.login.password}") String password) {
        if (username.isBlank() || username.length() > MAX_USERNAME_LENGTH || !validPasswordLength(password)) {
            throw new IllegalArgumentException("Configure a valid demo account and a password of 12 to 72 bytes.");
        }
        this.tokens = new JwtTokens(key, issuer);
        this.username = username;
        this.hash = encoder.encode(password);
    }

    /** Credentials supplied only to the authentication endpoint. */
    public record Login(@NotBlank @Size(max = MAX_USERNAME_LENGTH) String username,
                        @NotBlank @Size(max = MAX_PASSWORD_BYTES) String password) { }

    /** Short-lived bearer token response. */
    public record Token(String accessToken, String tokenType, long expiresIn) { }

    /** Offloads CPU-intensive BCrypt verification from the Netty event loop. */
    @PostMapping("/token")
    public Mono<Token> login(@Valid @RequestBody Login body) {
        return Mono.fromCallable(() -> authenticate(body)).subscribeOn(Schedulers.boundedElastic());
    }

    /** Verifies credentials and creates an experience-only token. */
    private Token authenticate(Login body) {
        boolean passwordMatches = validPasswordLength(body.password()) && encoder.matches(body.password(), hash);
        if (!passwordMatches || !username.equals(body.username())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Credenciales inválidas.");
        }
        return new Token(tokens.issue(username, "experience", TOKEN_TTL), "Bearer", TOKEN_TTL.toSeconds());
    }

    /** Validates the byte limit imposed by BCrypt, including multibyte characters. */
    private boolean validPasswordLength(String value) {
        int bytes = value.getBytes(StandardCharsets.UTF_8).length;
        return bytes >= MIN_PASSWORD_LENGTH && bytes <= MAX_PASSWORD_BYTES;
    }
}
