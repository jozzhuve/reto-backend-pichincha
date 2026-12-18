package pe.reto.common;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Emite tokens HS256 de corta duración y genera el material de verificación desde la configuración externa.
 */
public final class JwtTokens {
    /**
     * Nombre del algoritmo HMAC-SHA256 en la API criptográfica de Java.
     */
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_KEY_BYTES = 32;
    private final SecretKey key;
    private final String issuer;
    private final JwtEncoder encoder;

    /**
     * Construye un emisor de tokens a partir de una clave aleatoria codificada en Base64.
     */
    public JwtTokens(String encoded, String issuer) {
        byte[] bytes = Base64.getDecoder().decode(encoded);
        if (bytes.length < MIN_KEY_BYTES) {
            throw new IllegalArgumentException("JWT key requires at least 32 random bytes.");
        }
        this.key = new SecretKeySpec(bytes, HMAC_ALGORITHM);
        this.issuer = issuer;
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    /**
     * Devuelve una copia defensiva de la clave de verificación.
     */
    public SecretKey key() {
        return new SecretKeySpec(key.getEncoded(), key.getAlgorithm());
    }

    /**
     * Devuelve el emisor esperado del token.
     */
    public String issuer() {
        return issuer;
    }

    /**
     * Firma un token asociado a una única audiencia y al ámbito correspondiente.
     */
    public String issue(String subject, String audience, Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(subject).audience(List.of(audience))
            .issuedAt(now).expiresAt(now.plus(ttl)).id(UUID.randomUUID().toString()).claim("scope", audience).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
