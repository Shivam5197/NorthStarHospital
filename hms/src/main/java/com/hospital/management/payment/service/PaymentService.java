package com.hospital.management.payment.service;

import com.hospital.management.billing.entity.Invoice;
import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.exception.PaymentGatewayException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.integration.paymentgateway.PaymentGatewayClient;
import com.hospital.management.integration.paymentgateway.PaymentGatewayProperties;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.patient.service.PatientAccess;
import com.hospital.management.payment.entity.Payment;
import com.hospital.management.payment.entity.Refund;
import com.hospital.management.payment.repository.PaymentRepository;
import com.hospital.management.payment.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final BillingService billingService;
    private final PaymentGatewayClient gatewayClient;
    private final PaymentGatewayProperties properties;
    private final PatientAccess patientAccess;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final CodeGenerator codeGenerator;

    public record StartedPayment(Payment payment, String checkoutUrl) {}

    @Transactional
    public StartedPayment initiate(Long invoiceId) {
        Invoice invoice = billingService.get(invoiceId);
        patientAccess.assertCanView(invoice.getPatient());
        if (invoice.getStatus() == Invoice.Status.PAID || invoice.getStatus() == Invoice.Status.CANCELLED) {
            throw BusinessException.badRequest("This invoice is not open for payment.");
        }
        var balance = billingService.balance(invoice);
        if (balance.signum() <= 0) {
            throw BusinessException.badRequest("Nothing is due on this invoice.");
        }
        Optional<Payment> pending = paymentRepository.findFirstByInvoiceIdAndStatusOrderByCreatedAtDesc(
                invoice.getId(), Payment.Status.PENDING);
        if (pending.isPresent() && pending.get().getGatewayReference() != null) {
            return new StartedPayment(pending.get(), checkoutUrl(pending.get().getGatewayReference()));
        }
        Payment payment = new Payment();
        payment.setPaymentCode(codeGenerator.next("PAY"));
        payment.setInvoice(invoice);
        payment.setAmount(balance);
        payment.setStatus(Payment.Status.PENDING);
        payment.setIdempotencyKey(payment.getPaymentCode());
        payment = paymentRepository.save(payment);
        try {
            PaymentGatewayClient.GatewayPayment created = gatewayClient.createPayment(
                    invoice.getInvoiceCode(), balance, "/api/payments/webhook");
            payment.setGatewayReference(created.reference());
            auditService.record("PAYMENT_INITIATED", "Payment", payment.getPaymentCode(), created.reference());
            String url = created.checkoutUrl() == null ? checkoutUrl(created.reference()) : created.checkoutUrl();
            return new StartedPayment(payment, url);
        } catch (PaymentGatewayException ex) {
            payment.setStatus(Payment.Status.FAILED);
            payment.setFailureReason("Gateway unavailable");
            throw ex;
        }
    }

    @Transactional
    public Payment verifyAndApply(String reference) {
        Payment payment = paymentRepository.findByGatewayReference(reference)
                .orElseThrow(() -> BusinessException.notFound("Unknown payment reference."));
        if (payment.getStatus() != Payment.Status.PENDING) {
            return payment;
        }
        PaymentGatewayClient.GatewayStatus status = gatewayClient.fetchStatus(reference);
        if (!reference.equals(status.reference())) {
            throw new PaymentGatewayException("Gateway status reference did not match.");
        }
        if ("SUCCESS".equalsIgnoreCase(status.status())) {
            payment.setStatus(Payment.Status.SUCCESS);
            payment.setPaidAt(HospitalClock.now());
            billingService.refreshStatus(payment.getInvoice());
            notificationService.notify(payment.getInvoice().getPatient().getUser(), "PAYMENT", "Payment received",
                    payment.getPaymentCode() + " for " + payment.getInvoice().getInvoiceCode() + " is confirmed.");
            auditService.record("PAYMENT_SUCCESS", "Payment", payment.getPaymentCode(), reference);
        } else if ("FAILED".equalsIgnoreCase(status.status())) {
            payment.setStatus(Payment.Status.FAILED);
            payment.setFailureReason("Declined by gateway");
            notificationService.notify(payment.getInvoice().getPatient().getUser(), "PAYMENT", "Payment failed",
                    "Payment for " + payment.getInvoice().getInvoiceCode() + " was not completed.");
            auditService.record("PAYMENT_FAILED", "Payment", payment.getPaymentCode(), reference);
        }
        return payment;
    }

    @Transactional
    public Payment handleWebhook(String reference, String claimedStatus, String signature) {
        if (reference == null || claimedStatus == null || signature == null) {
            throw BusinessException.badRequest("Incomplete webhook.");
        }
        String expected = sign(reference, claimedStatus);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8))) {
            throw BusinessException.forbidden("Webhook signature is invalid.");
        }
        return verifyAndApply(reference);
    }

    @Transactional
    public Refund refund(Long paymentId, String reason) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> BusinessException.notFound("Payment not found."));
        if (payment.getStatus() != Payment.Status.SUCCESS) {
            throw BusinessException.badRequest("Only a successful payment can be refunded.");
        }
        PaymentGatewayClient.GatewayRefund gatewayRefund = gatewayClient.refund(
                payment.getGatewayReference(), payment.getAmount(), reason);
        if (!"COMPLETED".equalsIgnoreCase(gatewayRefund.status()) && !"SUCCESS".equalsIgnoreCase(gatewayRefund.status())) {
            throw new PaymentGatewayException("Gateway did not confirm the refund.");
        }
        Refund refund = new Refund();
        refund.setRefundCode(codeGenerator.next("REF"));
        refund.setPayment(payment);
        refund.setAmount(payment.getAmount());
        refund.setReason(reason);
        refund.setStatus(Refund.Status.COMPLETED);
        refund.setGatewayRefundRef(gatewayRefund.refundReference());
        Refund saved = refundRepository.save(refund);
        payment.setStatus(Payment.Status.REFUNDED);
        billingService.refreshStatus(payment.getInvoice());
        notificationService.notify(payment.getInvoice().getPatient().getUser(), "PAYMENT", "Refund completed",
                saved.getRefundCode() + " for " + payment.getPaymentCode());
        auditService.record("REFUND", "Refund", saved.getRefundCode(), payment.getPaymentCode());
        return saved;
    }

    public String sign(String reference, String status) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getWebhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal((reference + "|" + status).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not sign webhook payload", ex);
        }
    }

    private String checkoutUrl(String reference) {
        return properties.getBaseUrl() + "/checkout/" + reference;
    }
}
