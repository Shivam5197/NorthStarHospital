package com.hospital.management.integration.paymentgateway;

import java.math.BigDecimal;

/**
 * Hospital-facing contract for an existing payment gateway.
 * Map the wire format in {@link GatewayPayloadMapper} when the real API spec arrives.
 * Billing code depends only on this interface.
 */
public interface PaymentGatewayClient {
    GatewayPayment createPayment(String invoiceCode, BigDecimal amount, String callbackUrl);

    GatewayStatus fetchStatus(String reference);

    GatewayRefund refund(String paymentReference, BigDecimal amount, String reason);

    record GatewayPayment(String reference, String status, String checkoutUrl) {}

    record GatewayStatus(String reference, String status, BigDecimal amount) {}

    record GatewayRefund(String refundReference, String status) {}
}
