package com.hospital.management.integration.paymentgateway;

import com.hospital.management.common.exception.PaymentGatewayException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@Component
public class WebClientPaymentGatewayClient implements PaymentGatewayClient {
    private final WebClient webClient;
    private final PaymentGatewayProperties properties;
    private final GatewayPayloadMapper mapper;

    public WebClientPaymentGatewayClient(WebClient paymentWebClient, PaymentGatewayProperties properties,
                                         GatewayPayloadMapper mapper) {
        this.webClient = paymentWebClient;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Override
    public GatewayPayment createPayment(String invoiceCode, BigDecimal amount, String callbackUrl) {
        try {
            Map<?, ?> response = webClient.post()
                    .uri(properties.getPaths().getCreatePayment())
                    .bodyValue(mapper.createBody(invoiceCode, amount, callbackUrl))
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(properties.getReadTimeout().plusSeconds(1));
            if (response == null || response.get("reference") == null) {
                throw new PaymentGatewayException("Payment gateway returned an empty reference.");
            }
            log.info("Gateway accepted payment for invoice {}", invoiceCode);
            return mapper.createResponse(response, properties.getBaseUrl() + "/checkout/" + response.get("reference"));
        } catch (PaymentGatewayException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Gateway createPayment failed for invoice {}: {}", invoiceCode, ex.getClass().getSimpleName());
            throw new PaymentGatewayException("Payment gateway is unavailable. No charge was made.");
        }
    }

    @Override
    public GatewayStatus fetchStatus(String reference) {
        try {
            Map<?, ?> response = webClient.get()
                    .uri(properties.getPaths().getVerifyPayment(), reference)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(properties.getReadTimeout().plusSeconds(1));
            if (response == null) {
                throw new PaymentGatewayException("Payment gateway did not return a status.");
            }
            return mapper.statusResponse(response);
        } catch (PaymentGatewayException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Gateway status check failed for reference {}", reference);
            throw new PaymentGatewayException("Could not verify payment status with the gateway.");
        }
    }

    @Override
    public GatewayRefund refund(String paymentReference, BigDecimal amount, String reason) {
        try {
            Map<?, ?> response = webClient.post()
                    .uri(properties.getPaths().getRefund())
                    .bodyValue(mapper.refundBody(paymentReference, amount, reason))
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(properties.getReadTimeout().plusSeconds(1));
            if (response == null) {
                throw new PaymentGatewayException("Payment gateway did not accept the refund.");
            }
            log.info("Gateway refund requested for reference {}", paymentReference);
            return mapper.refundResponse(response);
        } catch (PaymentGatewayException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new PaymentGatewayException("Refund could not be sent to the payment gateway.");
        }
    }
}
