package pe.reto.common;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

/** Aplica autenticación sin estado mediante tokens Bearer y aísla audiencias y ámbitos. */
@Configuration
@EnableWebFluxSecurity
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {
    private static final String EXPERIENCE_AUDIENCE = "experience";
    private static final int MAX_SUBJECT_LENGTH = 200;
    /** Construye el decodificador de entrada con la clave y el emisor propios de cada servicio. */
    @Bean
    public ReactiveJwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String encoded,
                                          @Value("${app.jwt.issuer}") String issuer,
                                          @Value("${app.jwt.audience}") String audience) {
        JwtTokens tokens = new JwtTokens(encoded, issuer);
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withSecretKey(tokens.key())
                .macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> required = jwt -> validClaims(jwt, audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid token claims", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), required));
        return decoder;
    }

    /** Valida las declaraciones obligatorias, además del emisor y las marcas de tiempo. */
    private boolean validClaims(Jwt jwt, String audience) {
        return jwt.getAudience() != null && jwt.getAudience().size() == 1
                && jwt.getAudience().contains(audience) && validSubject(jwt);
    }

    /** Exige una fecha de expiración y una identidad del solicitante no vacía y de longitud limitada. */
    private boolean validSubject(Jwt jwt) {
        return jwt.getExpiresAt() != null && jwt.getSubject() != null
                && !jwt.getSubject().isBlank() && jwt.getSubject().length() <= MAX_SUBJECT_LENGTH;
    }

    /** Permite solo las rutas públicas documentadas; las credenciales Bearer no se almacenan en cookies. */
    @Bean
    public SecurityWebFilterChain security(ServerHttpSecurity http, @Value("${app.jwt.audience}") String audience) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .requestCache(ServerHttpSecurity.RequestCacheSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(registry -> {
                    registry.pathMatchers("/actuator/health").permitAll();
                    registry.pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**").permitAll();
                    if (EXPERIENCE_AUDIENCE.equals(audience)) {
                        registry.pathMatchers("/auth/token").permitAll();
                    }
                    registry.anyExchange().hasAuthority("SCOPE_" + audience);
                })
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
