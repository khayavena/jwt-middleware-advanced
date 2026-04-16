package com.middleware.jwt.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Base64;

public class JwtUtil {

    /** HMAC-SHA256 requires a minimum of 256 bits (32 bytes). */
    private static final int MIN_KEY_BYTES = 32;

    private final String secret;
    private final String issuer;

    public JwtUtil(String secret, String issuer) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(
                    "jwt.secret must not be blank. " +
                    "Generate one with: openssl rand -base64 32");
        }
        this.secret = secret;
        this.issuer = issuer;
    }

    /**
     * Derives the HMAC-SHA256 signing key from the configured secret.
     *
     * <p>auth-pulse-service stores the secret as a Base64-encoded string and decodes it
     * before constructing the HMAC key.  This method mirrors that behaviour so that
     * tokens issued by auth-pulse-service are accepted here.  If the value is not
     * valid Base64 (e.g. a plain-text secret in tests) the raw UTF-8 bytes are used
     * as a fallback.
     *
     * <p>A minimum of {@value MIN_KEY_BYTES} bytes is enforced.  Keys shorter than this
     * are rejected with a clear error message rather than the cryptic
     * {@code WeakKeyException} that jjwt throws internally.
     */
    private Key key() {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException e) {
            // Not Base64-encoded — treat as raw UTF-8 (e.g. plain-text test secret)
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }

        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(String.format(
                    "jwt.secret is too short: %d bytes after decoding but HMAC-SHA256 " +
                    "requires at least %d bytes. Generate a safe secret with: " +
                    "openssl rand -base64 32",
                    keyBytes.length, MIN_KEY_BYTES));
        }

        return Keys.hmacShaKeyFor(keyBytes);
    }

    public Claims parse(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key())
                .requireIssuer(issuer)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String getUsername(String token) {
        return getUsername(parse(token));
    }

    public String getUsername(Claims claims) {
        return claims.getSubject();
    }

    public String getUserId(String token) {
        return getUserId(parse(token));
    }

    public String getUserId(Claims claims) {
        // auth-pulse-service uses "userId" claim; fall back to "id" then subject
        Object id = claims.get("userId");
        if (id == null) id = claims.get("id");
        if (id == null) return claims.getSubject();
        return id.toString();
    }
}