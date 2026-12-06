package com.ecolab.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 * Beans JWT : la clé HMAC, l'encodeur (signer au login), le décodeur (vérifier à chaque requête)
 * et la conversion de la claim "roles" en autorités Spring Security.
 */
@Configuration
public class JwtConfig {

    private static final int MIN_KEY_BYTES = 32; // 256 bits, minimum pour HS256

    @Bean
    SecretKey jwtSecretKey(JwtProperties props) {
        byte[] bytes = Base64.getDecoder().decode(props.secret());
        if (bytes.length < MIN_KEY_BYTES) {
            // Fail fast : une clé courte rendrait les jetons forgeables
            throw new IllegalStateException("ecolab.jwt.secret doit faire au moins 256 bits (32 octets)");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key, JwtProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Vérifie la signature (fait par le décodeur) + exp/nbf + iss = "ecolab"
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(props.issuer()));
        return decoder;
    }

    /** Claim "roles": ["ADMIN"] → autorité ROLE_ADMIN (ce que hasRole('ADMIN') vérifie). */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter; // le nom de l'utilisateur (authentication.getName()) = claim "sub" = email
    }
}
