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
@ConfigurationProperties(prefix = "app.password-reset")
public class PasswordResetProperties {

    @Positive
    private long tokenExpirationMinutes = 30L;

    @NotBlank
    private String frontendResetUrl = "http://localhost:4200/reset-password";
}