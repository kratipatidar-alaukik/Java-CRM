package com.crm.backend.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    @NotBlank(message = "JWT secret must not be blank")
    private String secret;

    /**
     * Access token lifetime in milliseconds (default: 15 minutes).
     */
    @Positive
    private long accessTokenExpirationMs = 900_000L;

    /**
     * Refresh token lifetime in milliseconds (default: 7 days).
     */
    @Positive
    private long refreshTokenExpirationMs = 604_800_000L;

    private String issuer = "crm-backend";
}