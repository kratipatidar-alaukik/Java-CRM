package com.crm.backend.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "app.super-admin")
public class SuperAdminProperties {

    @NotBlank
    private String firstName = "Super";

    @NotBlank
    private String lastName = "Admin";

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String password;

    private String phone;
}