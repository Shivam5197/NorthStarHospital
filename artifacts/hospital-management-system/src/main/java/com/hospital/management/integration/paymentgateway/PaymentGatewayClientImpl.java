package com.hospital.management.integration.paymentgateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
public class PaymentGatewayClientImpl implements PaymentGatewayClient {

    private final WebClient webClient;

    public PaymentGatewayClientImpl(@Value("\${payment.gateway.base-url}") String baseUrl,
                                    @Value("\${payment.gateway.api-key}") String apiKey) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    @Override
    public Map<String, Object> createPaymentRequest(Map<String, Object> request) {
        log.info("Creating payment request");
        // Placeholder - map to actual gateway API later
        Map<String, Object> response = new HashMap<>();
        response.put("transactionId", "TXN-" + System.currentTimeMillis());
        response.put("status", "PENDING");
        response.put("paymentUrl", "https://gateway.example.com/pay");
        return response;
    }

    @Override
    public Map<String, Object> verifyPaymentStatus(String transactionId) {
        log.info("Verifying payment status for: {}", transactionId);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "SUCCESS");
        return response;
    }

    @Override
    public Map<String, Object> processRefund(String transactionId, double amount) {
        log.info("Processing refund for: {}", transactionId);
        Map<String, Object> response = new HashMap<>();
        response.put("refundId", "REF-" + System.currentTimeMillis());
        response.put("status", "INITIATED");
        return response;
    }
}
