package pe.reto.common;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Issues short-lived HS256 tokens and builds verification material from external configuration. */
public final class JwtTokens {
    private static final int MIN_KEY_BYTES = 32;
    private final SecretKey key;
    private final String issuer;
    private final JwtEncoder encoder;

    /** Constructs a token issuer from a base64-encoded random secret. */
    public JwtTokens(String encoded, String issuer) {
        byte[] bytes = Base64.getDecoder().decode(encoded);
        if (bytes.length < MIN_KEY_BYTES) {
            throw new IllegalArgumentException("JWT key requires at least 32 random bytes.");
        }
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
        this.issuer = issuer;
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    /** Returns a defensive copy of the verification key. */
    public SecretKey key() {
        return new SecretKeySpec(key.getEncoded(), key.getAlgorithm());
    }

    /** Returns the expected token issuer. */
    public String issuer() {
        return issuer;
    }

    /** Signs a token bound to a single audience and its matching scope. */
    public String issue(String subject, String audience, Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(subject).audience(List.of(audience))
                .issuedAt(now).expiresAt(now.plus(ttl)).id(UUID.randomUUID().toString()).claim("scope", audience).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
