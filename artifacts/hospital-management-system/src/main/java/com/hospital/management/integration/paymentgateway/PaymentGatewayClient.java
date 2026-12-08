package com.hospital.management.integration.paymentgateway;

import java.util.Map;

public interface PaymentGatewayClient {
    Map<String, Object> createPaymentRequest(Map<String, Object> request);
    Map<String, Object> verifyPaymentStatus(String transactionId);
    Map<String, Object> processRefund(String transactionId, double amount);
}
