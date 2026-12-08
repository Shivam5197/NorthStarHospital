package com.hospital.management.integration.paymentgateway;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "payment.gateway")
public class PaymentGatewayProperties {
    private String baseUrl;
    private String apiKey;
    private String apiKeyHeader = "X-Api-Key";
    private String webhookSecret;
    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(10);
    private Paths paths = new Paths();

    @Getter
    @Setter
    public static class Paths {
        private String createPayment = "/payments";
        private String verifyPayment = "/payments/{reference}";
        private String refund = "/refunds";
    }
}
