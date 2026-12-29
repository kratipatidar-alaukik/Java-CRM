package com.crm.backend.security.jwt;

import com.crm.backend.config.JwtProperties;
import com.crm.backend.security.principal.CustomUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JwtService {

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_TOKEN_VERSION = "tv";
    public static final String CLAIM_TOKEN_TYPE = "type";
    public static final String TYPE_ACCESS = "ACCESS";
    public static final String TYPE_REFRESH = "REFRESH";

    private final JwtProperties jwtProperties;
    private volatile String cachedSecret;
    private volatile SecretKey cachedSigningKey;
    private volatile JwtParser cachedParser;

    public String generateAccessToken(CustomUserDetails userDetails) {
        return buildToken(
                userDetails,
                TYPE_ACCESS,
                jwtProperties.getAccessTokenExpirationMs()
        );
    }

    public String generateRefreshToken(CustomUserDetails userDetails) {
        return buildToken(
                userDetails,
                TYPE_REFRESH,
                jwtProperties.getRefreshTokenExpirationMs()
        );
    }

    private String buildToken(CustomUserDetails userDetails, String tokenType, long expirationMs) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .issuer(jwtProperties.getIssuer())
                .subject(userDetails.getEmail())
                .claims(Map.of(
                        CLAIM_USER_ID, userDetails.getId(),
                        CLAIM_ROLE, userDetails.getRoleName().name(),
                        CLAIM_TOKEN_VERSION, userDetails.getTokenVersion(),
                        CLAIM_TOKEN_TYPE, tokenType
                ))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractTokenType(String token) {
        return extractAllClaims(token).get(CLAIM_TOKEN_TYPE, String.class);
    }

    public Integer extractTokenVersion(String token) {
        return extractAllClaims(token).get(CLAIM_TOKEN_VERSION, Integer.class);
    }

    public Claims parseAccessClaims(String token) {
        return extractAllClaims(token);
    }

    public boolean isAccessClaimsValid(Claims claims, CustomUserDetails userDetails) {
        return areClaimsValid(claims, userDetails, TYPE_ACCESS);
    }

    public boolean isAccessTokenValid(String token, CustomUserDetails userDetails) {
        return isTokenValid(token, userDetails, TYPE_ACCESS);
    }

    public boolean isRefreshTokenValid(String token, CustomUserDetails userDetails) {
        return isTokenValid(token, userDetails, TYPE_REFRESH);
    }

    private boolean isTokenValid(String token, CustomUserDetails userDetails, String expectedType) {
        return areClaimsValid(extractAllClaims(token), userDetails, expectedType);
    }

    private boolean areClaimsValid(Claims claims, CustomUserDetails userDetails, String expectedType) {
        String email = claims.getSubject();
        String tokenType = claims.get(CLAIM_TOKEN_TYPE, String.class);
        Integer tokenVersion = claims.get(CLAIM_TOKEN_VERSION, Integer.class);
        Date expiration = claims.getExpiration();

        return email != null
                && email.equalsIgnoreCase(userDetails.getEmail())
                && expectedType.equals(tokenType)
                && tokenVersion != null
                && tokenVersion.equals(userDetails.getTokenVersion())
                && expiration != null
                && expiration.after(new Date())
                && userDetails.isEnabled();
    }

    private Claims extractAllClaims(String token) {
        return getParser()
                .parseSignedClaims(token)
                .getPayload();
    }

    private JwtParser getParser() {
        SecretKey key = getSigningKey();
        JwtParser parser = this.cachedParser;
        if (parser == null || key != this.cachedSigningKey) {
            parser = Jwts.parser().verifyWith(key).build();
            this.cachedParser = parser;
        }
        return parser;
    }

    private SecretKey getSigningKey() {
        String secret = jwtProperties.getSecret().trim();
        SecretKey key = this.cachedSigningKey;
        if (key != null && secret.equals(this.cachedSecret)) {
            return key;
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
            if (keyBytes.length < 32) {
                keyBytes = secret.getBytes(StandardCharsets.UTF_8);
            }
        } catch (Exception ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        SecretKey builtKey = Keys.hmacShaKeyFor(keyBytes);
        this.cachedSecret = secret;
        this.cachedSigningKey = builtKey;
        this.cachedParser = Jwts.parser().verifyWith(builtKey).build();
        return builtKey;
    }
}