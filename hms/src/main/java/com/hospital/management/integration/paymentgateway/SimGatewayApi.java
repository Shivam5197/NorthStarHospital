package com.hospital.management.integration.paymentgateway;

import com.hospital.management.common.exception.BusinessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/sim-gateway")
public class SimGatewayApi {
    public record Tx(String reference, String invoiceRef, BigDecimal amount, String status) {}

    static final Map<String, Tx> STORE = new ConcurrentHashMap<>();
    private final PaymentGatewayProperties properties;

    public SimGatewayApi(PaymentGatewayProperties properties) {
        this.properties = properties;
    }

    @PostMapping("/payments")
    public Map<String, Object> create(@RequestHeader(value = "X-Api-Key", required = false) String key,
                                      @RequestBody Map<String, Object> body) {
        checkKey(key);
        String reference = "GW" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        STORE.put(reference, new Tx(reference, String.valueOf(body.get("invoiceRef")), amount, "PENDING"));
        return Map.of(
                "reference", reference,
                "status", "PENDING",
                "checkoutUrl", "/sim-gateway/checkout/" + reference,
                "amount", amount
        );
    }

    @GetMapping("/payments/{reference}")
    public Map<String, Object> status(@RequestHeader(value = "X-Api-Key", required = false) String key,
                                      @PathVariable String reference) {
        checkKey(key);
        Tx tx = STORE.get(reference);
        if (tx == null) {
            throw BusinessException.notFound("Unknown gateway reference.");
        }
        return Map.of("reference", tx.reference(), "status", tx.status(), "amount", tx.amount());
    }

    @PostMapping("/refunds")
    public Map<String, Object> refund(@RequestHeader(value = "X-Api-Key", required = false) String key,
                                      @RequestBody Map<String, Object> body) {
        checkKey(key);
        String reference = String.valueOf(body.get("reference"));
        Tx tx = STORE.get(reference);
        if (tx == null || !"SUCCESS".equals(tx.status())) {
            throw BusinessException.badRequest("Only a successful sandbox payment can be refunded.");
        }
        STORE.put(reference, new Tx(tx.reference(), tx.invoiceRef(), tx.amount(), "REFUNDED"));
        return Map.of("refundReference", "RFD" + reference.substring(2), "status", "COMPLETED");
    }

    private void checkKey(String key) {
        if (key == null || !key.equals(properties.getApiKey())) {
            throw BusinessException.forbidden("Gateway API key was rejected.");
        }
    }
}
