package com.hospital.management.integration.paymentgateway;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The only class that knows the external JSON field names.
 * It currently speaks the bundled sandbox gateway. Replace the keys here
 * when the production gateway specification is provided. Do not leak those
 * keys into billing or invoice code.
 */
@Component
public class GatewayPayloadMapper {
    public Map<String, Object> createBody(String invoiceCode, BigDecimal amount, String callbackUrl) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("invoiceRef", invoiceCode);
        body.put("amount", amount);
        body.put("currency", "INR");
        body.put("callbackUrl", callbackUrl);
        return body;
    }

    public PaymentGatewayClient.GatewayPayment createResponse(Map<?, ?> body, String fallbackCheckout) {
        String reference = String.valueOf(body.get("reference"));
        Object statusValue = body.get("status");
        String status = statusValue == null ? "PENDING" : String.valueOf(statusValue);
        Object checkout = body.get("checkoutUrl");
        return new PaymentGatewayClient.GatewayPayment(reference, status,
                checkout == null ? fallbackCheckout : String.valueOf(checkout));
    }

    public PaymentGatewayClient.GatewayStatus statusResponse(Map<?, ?> body) {
        BigDecimal amount = body.get("amount") == null ? null : new BigDecimal(String.valueOf(body.get("amount")));
        return new PaymentGatewayClient.GatewayStatus(
                String.valueOf(body.get("reference")),
                String.valueOf(body.get("status")),
                amount);
    }

    public Map<String, Object> refundBody(String reference, BigDecimal amount, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reference", reference);
        body.put("amount", amount);
        body.put("reason", reason);
        return body;
    }

    public PaymentGatewayClient.GatewayRefund refundResponse(Map<?, ?> body) {
        Object statusValue = body.get("status");
        String status = statusValue == null ? "COMPLETED" : String.valueOf(statusValue);
        return new PaymentGatewayClient.GatewayRefund(
                String.valueOf(body.get("refundReference")),
                status);
    }
}
