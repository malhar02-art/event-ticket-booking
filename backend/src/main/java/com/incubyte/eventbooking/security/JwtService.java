package com.incubyte.eventbooking.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;

@Configuration
public class JwtService {
    private static final String ISSUER = "event-booking";
    private final SecretKey key;
    private final JwtEncoder encoder;

    public JwtService(@Value("${JWT_SECRET:}") String secret) throws NoSuchAlgorithmException {
        if (secret.isBlank()) {
            KeyGenerator generator = KeyGenerator.getInstance("HmacSHA256");
            generator.init(256);
            key = generator.generateKey();
        } else {
            byte[] bytes = Base64.getDecoder().decode(secret);
            if (bytes.length < 32) {
                throw new IllegalArgumentException("JWT_SECRET requires at least 32 decoded bytes");
            }
            key = new SecretKeySpec(bytes, "HmacSHA256");
        }
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }

    public String issue(String email) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(ISSUER).subject(email)
                .issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
