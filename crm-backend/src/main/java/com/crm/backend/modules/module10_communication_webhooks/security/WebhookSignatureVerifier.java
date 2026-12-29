package com.crm.backend.modules.module10_communication_webhooks.security;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Verifies inbound webhook payloads using HMAC-SHA256 signatures (raw hex or "sha256=<hex>").
 */
@Component
@RequiredArgsConstructor
public class WebhookSignatureVerifier {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final CommunicationProperties properties;

    public boolean isValid(String rawPayload, String signatureHeader) {
        return isValidWithSecret(rawPayload, signatureHeader, properties.getWebhookSecret());
    }

    /**
     * Verifies Meta WhatsApp Cloud API X-Hub-Signature-256 against the configured Meta App Secret
     * (falling back to the generic webhookSecret when App Secret is not set for local testing).
     */
    public boolean isValidForMeta(String rawPayload, String signatureHeader) {
        String appSecret = properties.getWhatsapp() != null ? properties.getWhatsapp().getAppSecret() : null;
        String effectiveSecret = (appSecret != null && !appSecret.isBlank())
                ? appSecret
                : properties.getWebhookSecret();
        return isValidWithSecret(rawPayload, signatureHeader, effectiveSecret);
    }

    public String computeHexSignature(String rawPayload) {
        return computeHexSignature(rawPayload, properties.getWebhookSecret());
    }

    public String computeHexSignature(String rawPayload, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM
            );
            mac.init(keySpec);
            byte[] digest = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 webhook signature", ex);
        }
    }

    private boolean isValidWithSecret(String rawPayload, String signatureHeader, String secret) {
        if (rawPayload == null || signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        if (secret == null || secret.isBlank()) {
            return false;
        }

        String normalizedProvided = signatureHeader.trim();
        if (normalizedProvided.regionMatches(true, 0, "sha256=", 0, 7)) {
            normalizedProvided = normalizedProvided.substring(7);
        }

        String expectedHex = computeHexSignature(rawPayload, secret);
        return MessageDigest.isEqual(
                expectedHex.toLowerCase().getBytes(StandardCharsets.UTF_8),
                normalizedProvided.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}
